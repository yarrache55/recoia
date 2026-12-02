import { Component, ElementRef, effect, inject, signal, viewChild } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ChatStore } from '../../core/chat.store';
import { ASSISTANT_NAME } from '../../branding';

/**
 * REUSABLE COMPONENT n°5 — the Biblio chat panel.
 * The conversation itself lives in ChatStore (a service), so the "Why?" buttons
 * of other components can also write in it.
 */
@Component({
  selector: 'app-biblio-chat',
  imports: [FormsModule, RouterLink],
  templateUrl: './biblio-chat.html',
  styleUrl: './biblio-chat.css'
})
export class BiblioChat {
  protected readonly chat = inject(ChatStore);
  protected readonly name = ASSISTANT_NAME;
  protected readonly draft = signal('');
  protected readonly suggestions = [
    'A short book to start machine learning',
    'Something to revise statistics',
    'Help me write my thesis'
  ];

  private readonly list = viewChild<ElementRef<HTMLElement>>('list');

  constructor() {
    // scroll to the last message each time a message is added
    effect(() => {
      this.chat.messages();
      this.chat.thinking();
      const el = this.list()?.nativeElement;
      if (el) setTimeout(() => (el.scrollTop = el.scrollHeight));
    });
  }

  protected send(text = this.draft()): void {
    this.chat.ask(text);
    this.draft.set('');
  }
}
