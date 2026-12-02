import { Component, input, model } from '@angular/core';

/**
 * REUSABLE COMPONENT n°3 — a group of selectable "chips".
 * Used for the interests (sign-up, profile: several choices) and for the
 * subject filter of the catalogue (one choice).
 * Usage: <app-chip-group [options]="subjects" [(selected)]="chosen" [multiple]="true" />
 * [(selected)] = two-way binding: the parent's value updates when the student clicks.
 */
@Component({
  selector: 'app-chip-group',
  templateUrl: './chip-group.html',
  styleUrl: './chip-group.css'
})
export class ChipGroup {
  readonly options = input.required<string[]>();
  readonly selected = model<string[]>([]);
  readonly multiple = input(true);
  readonly label = input('Choices');

  protected isOn(option: string): boolean {
    return this.selected().includes(option);
  }

  protected toggle(option: string): void {
    if (!this.multiple()) {
      this.selected.set(this.isOn(option) ? [] : [option]);
      return;
    }
    this.selected.update(list => (list.includes(option) ? list.filter(o => o !== option) : [...list, option]));
  }
}
