import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { RecommendationService } from '../../core/recommendation.service';
import { ActivityService } from '../../core/activity.service';
import { CatalogService } from '../../core/catalog.service';
import { ChatStore } from '../../core/chat.store';
import { errorMessage } from '../../core/auth.interceptor';
import { Recommendation } from '../../core/models';
import { BookCard } from '../../shared/book-card/book-card';
import { BiblioChat } from '../../shared/biblio-chat/biblio-chat';

/**
 * Home page: the AI recommendations + the Biblio chat.
 * Feedback loop: "Yes" / "No" are sent to activity-service, then the list is reloaded.
 */
@Component({
  selector: 'app-home',
  imports: [FormsModule, RouterLink, BookCard, BiblioChat],
  templateUrl: './home.html',
  styleUrl: './home.css'
})
export class Home implements OnInit {
  private recommendations = inject(RecommendationService);
  private activity = inject(ActivityService);
  private catalog = inject(CatalogService);
  private router = inject(Router);
  protected readonly auth = inject(AuthService);
  protected readonly chat = inject(ChatStore);

  protected readonly picks = signal<Recommendation[]>([]);
  protected readonly accepted = signal<number[]>([]);
  protected readonly genres = signal<string[]>([]);
  protected readonly loading = signal(true);
  protected readonly error = signal<string | null>(null);
  protected readonly notice = signal<string | null>(null);
  protected readonly search = signal('');

  protected readonly firstName = computed(() => this.auth.user()?.fullName.split(' ')[0] ?? '');

  ngOnInit(): void {
    this.load();
    this.catalog.genres().subscribe({ next: g => this.genres.set(g), error: () => this.genres.set([]) });
  }

  protected load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.recommendations.mine(10).subscribe({
      next: list => {
        this.picks.set(list);
        this.loading.set(false);
      },
      error: err => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      }
    });
  }

  protected yes(book: Recommendation): void {
    this.activity.feedback(book.bookId, true).subscribe({
      next: () => this.accepted.update(ids => [...ids, book.bookId]),
      error: err => this.error.set(errorMessage(err))
    });
  }

  protected no(book: Recommendation): void {
    this.activity.feedback(book.bookId, false).subscribe({
      next: () => {
        this.picks.update(list => list.filter(b => b.bookId !== book.bookId));
        this.notice.set(`Got it — books similar to “${book.title}” will rank lower.`);
      },
      error: err => this.error.set(errorMessage(err))
    });
  }

  protected why(book: Recommendation): void {
    this.chat.why(book.bookId, book.title);
  }

  protected isAccepted(book: Recommendation): boolean {
    return this.accepted().includes(book.bookId);
  }

  protected goSearch(): void {
    this.router.navigate(['/explore'], { queryParams: { q: this.search() || null } });
  }
}
