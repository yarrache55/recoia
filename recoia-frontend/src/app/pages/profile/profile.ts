import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { UserService } from '../../core/user.service';
import { errorMessage } from '../../core/auth.interceptor';
import { ChipGroup } from '../../shared/chip-group/chip-group';
import { PROGRAM_GROUPS, programValue } from '../../core/programs';

/** Edit my program, subjects and preferences -> the AI recomputes my profile vector. */
@Component({
  selector: 'app-profile',
  imports: [FormsModule, ChipGroup],
  templateUrl: './profile.html'
})
export class Profile implements OnInit {
  private auth = inject(AuthService);
  private users = inject(UserService);

  protected readonly groups = PROGRAM_GROUPS;
  protected readonly programValue = programValue;
  protected readonly subjects = signal<string[]>([]);
  protected readonly fullName = signal('');
  protected readonly email = signal('');
  protected readonly program = signal('');
  protected readonly interests = signal<string[]>([]);
  protected readonly preferences = signal('');
  protected readonly saving = signal(false);
  protected readonly message = signal<string | null>(null);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.auth.interests().subscribe({ next: s => this.subjects.set(s) });
    this.users.me().subscribe({
      next: u => {
        this.fullName.set(u.fullName);
        this.email.set(u.email);
        this.program.set(u.program ?? '');
        this.interests.set(u.interests);
        this.preferences.set(u.preferences ?? '');
      },
      error: err => this.error.set(errorMessage(err))
    });
  }

  protected save(): void {
    this.saving.set(true);
    this.message.set(null);
    this.error.set(null);
    this.users.updateMe({
      fullName: this.fullName(),
      program: this.program(),
      interests: this.interests(),
      preferences: this.preferences()
    }).subscribe({
      next: user => {
        this.auth.updateUser(user);
        this.message.set('Saved. Your next recommendations will use your new profile.');
        this.saving.set(false);
      },
      error: err => {
        this.error.set(errorMessage(err));
        this.saving.set(false);
      }
    });
  }
}