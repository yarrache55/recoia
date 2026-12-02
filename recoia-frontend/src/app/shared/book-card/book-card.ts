import { Component, computed, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { BookCover, CoverBook } from '../book-cover/book-cover';

/**
 * REUSABLE COMPONENT n°4 — a book in a list (cover + title + author + extras).
 * Used on the home page (recommendations), in the catalogue and in the favorites.
 * Extra buttons can be added inside the tag (content projection with <ng-content>):
 *   <app-book-card [book]="b" [match]="87"> <button>…</button> </app-book-card>
 */
@Component({
  selector: 'app-book-card',
  imports: [RouterLink, BookCover],
  templateUrl: './book-card.html',
  styleUrl: './book-card.css'
})
export class BookCard {
  readonly book = input.required<CoverBook>();
  readonly match = input<number | null>(null);
  readonly reason = input<string | null>(null);
  readonly pages = input<number | null>(null);

  protected readonly id = computed(() => this.book().id ?? this.book().bookId);
}
