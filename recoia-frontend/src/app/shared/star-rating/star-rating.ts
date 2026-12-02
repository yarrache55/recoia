import { Component, computed, input, output } from '@angular/core';

/**
 * REUSABLE COMPONENT n°2 — 5 stars.
 * - readonly: just shows a rating (e.g. the average of a book)
 * - otherwise: the student clicks a star and the component emits (rated)="..."
 * Usage: <app-star-rating [value]="myRating" (rated)="rate($event)" />
 */
@Component({
  selector: 'app-star-rating',
  templateUrl: './star-rating.html',
  styleUrl: './star-rating.css'
})
export class StarRating {
  readonly value = input<number | null>(null);
  readonly readonly = input(false);
  readonly rated = output<number>();

  protected readonly stars = computed(() =>
    [1, 2, 3, 4, 5].map(n => ({ n, filled: n <= Math.round(this.value() ?? 0) }))
  );
}
