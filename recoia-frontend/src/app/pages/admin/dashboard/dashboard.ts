import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { forkJoin } from 'rxjs';
import { ActivityService } from '../../../core/activity.service';
import { RecommendationService } from '../../../core/recommendation.service';
import { CatalogService } from '../../../core/catalog.service';
import { UserService } from '../../../core/user.service';
import { errorMessage } from '../../../core/auth.interceptor';
import { ActivityStats, RecommendationStats } from '../../../core/models';
import { ASSISTANT_NAME } from '../../../branding';

interface Bar { title: string; count: number; percent: number; }

/**
 * Admin dashboard: numbers from 3 microservices, loaded in parallel (forkJoin).
 * activity-service gives book ids; catalog-service gives their titles.
 */
@Component({
  selector: 'app-dashboard',
  templateUrl: './dashboard.html',
  styleUrl: './dashboard.css'
})
export class Dashboard implements OnInit {
  private activity = inject(ActivityService);
  private recommendations = inject(RecommendationService);
  private catalog = inject(CatalogService);
  private users = inject(UserService);

  protected readonly assistant = ASSISTANT_NAME;
  protected readonly activityStats = signal<ActivityStats | null>(null);
  protected readonly recoStats = signal<RecommendationStats | null>(null);
  protected readonly studentCount = signal(0);
  protected readonly titles = signal<Map<number, string>>(new Map());
  protected readonly error = signal<string | null>(null);

  protected readonly mostViewed = computed<Bar[]>(() =>
    toBars((this.activityStats()?.mostViewed ?? []).map(v => ({ title: this.titleOf(v.bookId), count: v.count })))
  );
  protected readonly mostRecommended = computed<Bar[]>(() =>
    toBars((this.recoStats()?.mostRecommended ?? []).map(r => ({ title: r.title, count: r.count })))
  );
  protected readonly acceptedPercent = computed(() => {
    const s = this.activityStats();
    const total = (s?.acceptedRecommendations ?? 0) + (s?.rejectedRecommendations ?? 0);
    return total === 0 ? 0 : Math.round((s!.acceptedRecommendations / total) * 100);
  });

  ngOnInit(): void {
    forkJoin({
      activity: this.activity.stats(),
      reco: this.recommendations.stats(),
      students: this.users.students(),
      books: this.catalog.allBooks()
    }).subscribe({
      next: ({ activity, reco, students, books }) => {
        this.titles.set(new Map(books.map(b => [b.id, b.title])));
        this.activityStats.set(activity);
        this.recoStats.set(reco);
        this.studentCount.set(students.length);
      },
      error: err => this.error.set(errorMessage(err))
    });
  }

  private titleOf(id: number): string {
    return this.titles().get(id) ?? `Book #${id}`;
  }
}

function toBars(items: { title: string; count: number }[]): Bar[] {
  const max = Math.max(1, ...items.map(i => i.count));
  return items.map(i => ({ ...i, percent: Math.round((i.count / max) * 100) }));
}
