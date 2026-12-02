import { Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ActivityService } from '../../core/activity.service';
import { CatalogService } from '../../core/catalog.service';
import { errorMessage } from '../../core/auth.interceptor';
import { Book } from '../../core/models';
import { BookCard } from '../../shared/book-card/book-card';

/**
 * My favorites: activity-service gives the ids, catalog-service gives the books.
 * forkJoin = wait for the 2 HTTP calls, then combine their results.
 */
@Component({
  selector: 'app-favorites',
  imports: [RouterLink, BookCard],
  templateUrl: './favorites.html'
})
export class Favorites implements OnInit {
  private activity = inject(ActivityService);
  private catalog = inject(CatalogService);

  protected readonly books = signal<Book[] | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    forkJoin({ ids: this.activity.myFavorites(), all: this.catalog.allBooks() }).subscribe({
      next: ({ ids, all }) => this.books.set(all.filter(b => ids.includes(b.id))),
      error: err => this.error.set(errorMessage(err))
    });
  }

  protected remove(book: Book): void {
    this.activity.removeFavorite(book.id).subscribe({
      next: () => this.books.update(list => (list ?? []).filter(b => b.id !== book.id)),
      error: err => this.error.set(errorMessage(err))
    });
  }
}
