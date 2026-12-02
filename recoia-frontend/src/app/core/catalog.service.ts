import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, map, shareReplay, tap } from 'rxjs';
import { Book, BookPage, BookRequest, ImportResult } from './models';

/** The fields we ask GraphQL for (the same fragment is reused by every query). */
const BOOK_FIELDS = 'id title author genre description tags publicationYear pages imageUrl';

/**
 * catalog-service.
 * - Students explore with GraphQL (POST /graphql): we ask exactly the fields we need.
 * - The admin manages the catalogue with REST (/api/books).
 */
@Injectable({ providedIn: 'root' })
export class CatalogService {
  private http = inject(HttpClient);
  private allBooks$?: Observable<Book[]>;

  // ---------------- GraphQL (students) ----------------

  search(search: string, genre: string | null, page: number, size = 12): Observable<BookPage> {
    const query = `query ($search: String, $genre: String, $page: Int, $size: Int) {
      books(search: $search, genre: $genre, page: $page, size: $size) {
        content { ${BOOK_FIELDS} } totalElements totalPages page
      }
    }`;
    return this.graphql<{ books: BookPage }>(query, { search: search || null, genre, page, size })
      .pipe(map(data => normalizePage(data.books)));
  }

  book(id: number): Observable<Book | null> {
    const query = `query ($id: ID!) { book(id: $id) { ${BOOK_FIELDS} } }`;
    return this.graphql<{ book: Book | null }>(query, { id })
      .pipe(map(data => (data.book ? normalize(data.book) : null)));
  }

  genres(): Observable<string[]> {
    return this.graphql<{ genres: string[] }>('{ genres }').pipe(map(data => data.genres));
  }

  /** The whole catalogue (max 100 books), cached: used to show titles from book ids. */
  allBooks(): Observable<Book[]> {
    if (!this.allBooks$) {
      this.allBooks$ = this.search('', null, 0, 100).pipe(
        map(page => page.content),
        shareReplay(1)
      );
    }
    return this.allBooks$;
  }

  /** Called after an admin change so the next allBooks() reloads. */
  clearCache(): void {
    this.allBooks$ = undefined;
  }

  /** One GraphQL call = one POST with {query, variables}; the answer is in "data". */
  private graphql<T>(query: string, variables: Record<string, unknown> = {}): Observable<T> {
    return this.http.post<{ data: T; errors?: { message: string }[] }>('/graphql', { query, variables })
      .pipe(map(res => {
        if (res.errors?.length) throw new Error(res.errors[0].message);
        return res.data;
      }));
  }

  // ---------------- REST (admin) ----------------

  list(): Observable<Book[]> {
    return this.http.get<Book[]>('/api/books');
  }

  create(book: BookRequest): Observable<Book> {
    return this.http.post<Book>('/api/books', book).pipe(tap(() => this.clearCache()));
  }

  update(id: number, book: BookRequest): Observable<Book> {
    return this.http.put<Book>(`/api/books/${id}`, book).pipe(tap(() => this.clearCache()));
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`/api/books/${id}`).pipe(tap(() => this.clearCache()));
  }

  importCsv(file: File): Observable<ImportResult> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<ImportResult>('/api/books/import', form).pipe(tap(() => this.clearCache()));
  }

  uploadCover(id: number, file: File): Observable<Book> {
    const form = new FormData();
    form.append('file', file);
    return this.http.post<Book>(`/api/books/${id}/image`, form).pipe(tap(() => this.clearCache()));
  }
}

/** GraphQL sends ids as strings ("ID" type): we convert them back to numbers. */
function normalize(book: Book): Book {
  return { ...book, id: Number(book.id) };
}

function normalizePage(page: BookPage): BookPage {
  return { ...page, content: page.content.map(normalize) };
}
