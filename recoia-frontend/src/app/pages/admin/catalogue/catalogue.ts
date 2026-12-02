import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CatalogService } from '../../../core/catalog.service';
import { RecommendationService } from '../../../core/recommendation.service';
import { errorMessage } from '../../../core/auth.interceptor';
import { Book, BookRequest } from '../../../core/models';
import { BookCover } from '../../../shared/book-cover/book-cover';

/** Empty form for "Add a book". */
function emptyForm(): BookRequest {
  return { title: '', author: '', genre: '', description: '', tags: [], publicationYear: null, pages: null };
}

/**
 * Admin catalogue (REST): add / edit / delete books, import a CSV file,
 * upload the real cover of a book (multimedia), compute the AI vectors.
 */
@Component({
  selector: 'app-catalogue',
  imports: [FormsModule, BookCover],
  templateUrl: './catalogue.html',
  styleUrl: './catalogue.css'
})
export class Catalogue implements OnInit {
  private catalog = inject(CatalogService);
  private recommendations = inject(RecommendationService);

  protected readonly books = signal<Book[]>([]);
  protected readonly filter = signal('');
  protected readonly message = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);
  protected readonly busy = signal(false);

  /** null = form closed, 0 = new book, otherwise the id of the edited book. */
  protected readonly editingId = signal<number | null>(null);
  protected readonly form = signal<BookRequest>(emptyForm());
  protected readonly tagsText = signal('');
  protected readonly confirmDeleteId = signal<number | null>(null);

  protected readonly filtered = computed(() => {
    const q = this.filter().toLowerCase().trim();
    return q ? this.books().filter(b => (b.title + ' ' + b.author + ' ' + b.genre).toLowerCase().includes(q)) : this.books();
  });

  ngOnInit(): void {
    this.load();
  }

  private load(): void {
    this.catalog.list().subscribe({
      next: list => this.books.set(list),
      error: err => this.error.set(errorMessage(err))
    });
  }

  private ok(text: string): void {
    this.message.set(text);
    this.error.set(null);
    this.busy.set(false);
  }

  private fail(err: unknown): void {
    this.error.set(errorMessage(err));
    this.message.set(null);
    this.busy.set(false);
  }

  // ---------- add / edit ----------
  protected openNew(): void {
    this.form.set(emptyForm());
    this.tagsText.set('');
    this.editingId.set(0);
  }

  protected openEdit(b: Book): void {
    this.form.set({
      title: b.title, author: b.author, genre: b.genre, description: b.description ?? '',
      tags: b.tags, publicationYear: b.publicationYear, pages: b.pages
    });
    this.tagsText.set(b.tags.join('; '));
    this.editingId.set(b.id);
  }

  protected patch(field: keyof BookRequest, value: unknown): void {
    this.form.update(f => ({ ...f, [field]: value }));
  }

  protected save(): void {
    const id = this.editingId();
    const body: BookRequest = {
      ...this.form(),
      tags: this.tagsText().split(/[;,]/).map(t => t.trim()).filter(t => t.length > 0)
    };
    this.busy.set(true);
    const call = id ? this.catalog.update(id, body) : this.catalog.create(body);
    call.subscribe({
      next: book => {
        this.editingId.set(null);
        this.load();
        this.ok(id ? `“${book.title}” updated.` : `“${book.title}” added to the catalogue.`);
      },
      error: err => this.fail(err)
    });
  }

  // ---------- delete (2 clicks to avoid mistakes) ----------
  protected remove(b: Book): void {
    if (this.confirmDeleteId() !== b.id) {
      this.confirmDeleteId.set(b.id);
      return;
    }
    this.busy.set(true);
    this.catalog.delete(b.id).subscribe({
      next: () => {
        this.confirmDeleteId.set(null);
        this.books.update(list => list.filter(x => x.id !== b.id));
        this.ok(`“${b.title}” deleted.`);
      },
      error: err => this.fail(err)
    });
  }

  // ---------- CSV import ----------
  protected importFile(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    this.busy.set(true);
    this.catalog.importCsv(file).subscribe({
      next: res => {
        this.load();
        const errors = res.errors.length ? ' Problems: ' + res.errors.join(' | ') : '';
        this.ok(`${file.name}: ${res.imported} book(s) imported, ${res.skipped} line(s) skipped.${errors}`);
        input.value = '';
      },
      error: err => {
        this.fail(err);
        input.value = '';
      }
    });
  }

  // ---------- cover upload ----------
  protected uploadCover(b: Book, event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    this.busy.set(true);
    this.catalog.uploadCover(b.id, file).subscribe({
      next: updated => {
        // "?v=" forces the browser to reload the new image
        const withVersion = { ...updated, imageUrl: updated.imageUrl + '?v=' + Date.now() };
        this.books.update(list => list.map(x => (x.id === b.id ? withVersion : x)));
        this.ok(`New cover saved for “${b.title}”.`);
        input.value = '';
      },
      error: err => {
        this.fail(err);
        input.value = '';
      }
    });
  }

  // ---------- AI vectors ----------
  protected syncAi(): void {
    this.busy.set(true);
    this.recommendations.syncCatalog().subscribe({
      next: res => this.ok(`AI vectors ready for ${res.booksWithVector} books (model: ${res.aiModel}).`),
      error: err => this.fail(err)
    });
  }
}
