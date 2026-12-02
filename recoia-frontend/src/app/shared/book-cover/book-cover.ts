import { Component, computed, input, signal } from '@angular/core';

/** The minimum a cover needs (works with Book, Recommendation and BookSuggestion). */
export interface CoverBook {
  id?: number;
  bookId?: number;
  title: string;
  author: string;
  imageUrl: string | null;
}

const PALETTE = [
  { bg: '#3E6FA8', ink: '#FFFFFF', ribbon: '#F2B544' },
  { bg: '#F2B544', ink: '#3B2F3F', ribbon: '#E9775F' },
  { bg: '#6F5BAA', ink: '#FFFFFF', ribbon: '#D9668A' },
  { bg: '#E9775F', ink: '#3B2F3F', ribbon: '#3E6FA8' },
  { bg: '#4E9A8F', ink: '#1E2B2A', ribbon: '#6F5BAA' },
  { bg: '#D9668A', ink: '#3B2F3F', ribbon: '#4E9A8F' }
];

const MOTIFS = [
  'M10 12l26 16 26-16M10 44l26-16 26 16M10 12v32M62 12v32',
  'M6 46c14 0 16-36 30-36s16 36 30 36',
  'M26 10l-14 18 14 18M46 10l14 18-14 18',
  'M16 12h40v32H16zM16 22h40M16 32h40',
  'M10 46V30M24 46V20M38 46V26M52 46V12M6 46h60',
  'M36 8v14M36 22L18 38M36 22l18 16M18 38v8M54 38v8'
];

/**
 * REUSABLE COMPONENT n°1 — a book cover.
 * - If the book has an image (uploaded by the admin) -> shows the real cover.
 * - Otherwise -> draws a colored cover with the title (color chosen from the book id,
 *   so the same book always has the same color).
 * Usage: <app-book-cover [book]="book" size="md" />
 */
@Component({
  selector: 'app-book-cover',
  templateUrl: './book-cover.html',
  styleUrl: './book-cover.css'
})
export class BookCover {
  readonly book = input.required<CoverBook>();
  readonly size = input<'sm' | 'md' | 'lg'>('md');

  /** true if the image URL is broken -> we draw the cover instead. */
  protected readonly imageFailed = signal(false);

  private readonly index = computed(() => {
    const id = this.book().id ?? this.book().bookId ?? hash(this.book().title);
    return Math.abs(id) % PALETTE.length;
  });

  protected readonly colors = computed(() => PALETTE[this.index()]);
  protected readonly motif = computed(() => MOTIFS[this.index()]);
  protected readonly showImage = computed(() => !!this.book().imageUrl && !this.imageFailed());
}

function hash(text: string): number {
  let h = 0;
  for (let i = 0; i < text.length; i++) h = (h * 31 + text.charCodeAt(i)) | 0;
  return h;
}
