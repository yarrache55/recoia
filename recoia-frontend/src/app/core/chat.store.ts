import { Injectable, inject, signal } from '@angular/core';
import { RecommendationService } from './recommendation.service';
import { BookSuggestion } from './models';
import { errorMessage } from './auth.interceptor';

export interface ChatMessage {
  from: 'student' | 'biblio';
  text: string;
  books?: BookSuggestion[];
  model?: string;
  error?: boolean;
}

/**
 * The conversation with Biblio, shared by the whole app:
 * the chat panel shows it, and the "Why?" buttons of the recommendation cards add to it.
 * Nothing is saved: the conversation disappears when the page is closed.
 */
@Injectable({ providedIn: 'root' })
export class ChatStore {
  private api = inject(RecommendationService);

  readonly messages = signal<ChatMessage[]>([]);
  readonly thinking = signal(false);

  /** Feature 1: search by describing the book you need. */
  ask(text: string): void {
    const question = text.trim();
    if (!question || this.thinking()) return;
    this.add({ from: 'student', text: question });
    this.thinking.set(true);
    this.api.ask(question).subscribe({
      next: res => this.add({ from: 'biblio', text: res.answer, books: res.books, model: res.model }),
      error: err => this.add({ from: 'biblio', text: errorMessage(err), error: true }),
      complete: () => this.thinking.set(false)
    });
  }

  /** Feature 2: "why is this book recommended to me?" */
  why(bookId: number, title: string): void {
    if (this.thinking()) return;
    this.add({ from: 'student', text: `Why do you recommend “${title}” to me?` });
    this.thinking.set(true);
    this.api.why(bookId).subscribe({
      next: res => this.add({ from: 'biblio', text: res.answer, model: res.model }),
      error: err => this.add({ from: 'biblio', text: errorMessage(err), error: true }),
      complete: () => this.thinking.set(false)
    });
  }

  private add(message: ChatMessage): void {
    this.messages.update(list => [...list, message]);
    if (message.error) this.thinking.set(false);
  }
}
