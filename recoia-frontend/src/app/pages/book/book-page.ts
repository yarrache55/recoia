import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CatalogService } from '../../core/catalog.service';
import { ActivityService } from '../../core/activity.service';
import { RecommendationService } from '../../core/recommendation.service';
import { errorMessage } from '../../core/auth.interceptor';
import { Book, BookActivity } from '../../core/models';
import { BookCover } from '../../shared/book-cover/book-cover';
import { StarRating } from '../../shared/star-rating/star-rating';
import { ASSISTANT_NAME } from '../../branding';

/**
 * Detail of one book.
 * Opening the page records a "view" (activity-service), which the AI uses as a small signal.
 */
@Component({
  selector: 'app-book-page',
  imports: [RouterLink, BookCover, StarRating],
  templateUrl: './book-page.html',
  styleUrl: './book-page.css'
})
export class BookPage implements OnInit {
  private route = inject(ActivatedRoute);
  private catalog = inject(CatalogService);
  private activity = inject(ActivityService);
  private recommendations = inject(RecommendationService);

  protected readonly assistant = ASSISTANT_NAME;
  protected readonly book = signal<Book | null>(null);
  protected readonly stats = signal<BookActivity | null>(null);
  protected readonly why = signal<{ text: string; model: string } | null>(null);
  protected readonly whyLoading = signal(false);
  protected readonly message = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    // the same component is reused when going from one book to another -> listen to the id
    this.route.paramMap.subscribe(params => {
      const id = Number(params.get('id'));
      this.book.set(null);
      this.stats.set(null);
      this.why.set(null);
      this.message.set(null);
      this.error.set(null);

      this.catalog.book(id).subscribe({
        next: b => (b ? this.book.set(b) : this.error.set('This book does not exist.')),
        error: err => this.error.set(errorMessage(err))
      });
      this.activity.addView(id).subscribe({ error: () => undefined });
      this.refreshStats(id);
    });
  }

  private refreshStats(id: number): void {
    this.activity.bookActivity(id).subscribe({ next: s => this.stats.set(s) });
  }

  protected rate(stars: number): void {
    const b = this.book();
    if (!b) return;
    this.activity.rate(b.id, stars).subscribe({
      next: () => {
        this.message.set('Thanks! Your rating will update your recommendations.');
        this.refreshStats(b.id);
      },
      error: err => this.error.set(errorMessage(err))
    });
  }

  protected toggleFavorite(): void {
    const b = this.book();
    const s = this.stats();
    if (!b || !s) return;
    const call = s.favorite ? this.activity.removeFavorite(b.id) : this.activity.addFavorite(b.id);
    call.subscribe({
      next: () => this.stats.set({ ...s, favorite: !s.favorite }),
      error: err => this.error.set(errorMessage(err))
    });
  }

  protected askWhy(): void {
    const b = this.book();
    if (!b) return;
    this.whyLoading.set(true);
    this.recommendations.why(b.id).subscribe({
      next: res => {
        this.why.set({ text: res.answer, model: res.model });
        this.whyLoading.set(false);
      },
      error: err => {
        this.error.set(errorMessage(err));
        this.whyLoading.set(false);
      }
    });
  }
}
