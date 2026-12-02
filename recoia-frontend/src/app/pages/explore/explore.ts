import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { CatalogService } from '../../core/catalog.service';
import { errorMessage } from '../../core/auth.interceptor';
import { BookPage } from '../../core/models';
import { BookCard } from '../../shared/book-card/book-card';
import { ChipGroup } from '../../shared/chip-group/chip-group';

/**
 * Explore the catalogue with GraphQL: text search + subject filter + pages.
 * The search is kept in the URL (?q=...&genre=...&page=...) so it can be shared or reloaded.
 */
@Component({
  selector: 'app-explore',
  imports: [FormsModule, BookCard, ChipGroup],
  templateUrl: './explore.html',
  styleUrl: './explore.css'
})
export class Explore implements OnInit {
  private catalog = inject(CatalogService);
  private route = inject(ActivatedRoute);
  private router = inject(Router);

  protected readonly genres = signal<string[]>([]);
  protected readonly selectedGenre = signal<string[]>([]);
  protected readonly search = signal('');
  protected readonly result = signal<BookPage | null>(null);
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.catalog.genres().subscribe({ next: g => this.genres.set(g) });

    // each time the URL changes -> new GraphQL query
    this.route.queryParamMap.subscribe(params => {
      const q = params.get('q') ?? '';
      const genre = params.get('genre');
      const page = Number(params.get('page') ?? 0);
      this.search.set(q);
      this.selectedGenre.set(genre ? [genre] : []);
      this.load(q, genre, page);
    });
  }

  private load(q: string, genre: string | null, page: number): void {
    this.loading.set(true);
    this.error.set(null);
    this.catalog.search(q, genre, page, 12).subscribe({
      next: res => {
        this.result.set(res);
        this.loading.set(false);
      },
      error: err => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      }
    });
  }

  /** Updates the URL; the subscription above does the search. */
  protected apply(page = 0): void {
    this.router.navigate([], {
      queryParams: {
        q: this.search() || null,
        genre: this.selectedGenre()[0] ?? null,
        page: page || null
      }
    });
  }

  protected onGenreChange(selected: string[]): void {
    this.selectedGenre.set(selected);
    this.apply();
  }
}
