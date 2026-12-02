import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { errorMessage } from '../../core/auth.interceptor';
import { ChipGroup } from '../../shared/chip-group/chip-group';
import { PROGRAM_GROUPS, programValue } from '../../core/programs';

@Component({
  selector: 'app-signup',
  imports: [FormsModule, RouterLink, ChipGroup],
  templateUrl: './signup.html',
  styleUrl: '../login/auth-page.css'
})
export class Signup implements OnInit {
  private auth = inject(AuthService);
  private router = inject(Router);

  protected readonly groups = PROGRAM_GROUPS;
  protected readonly programValue = programValue;
  protected readonly subjects = signal<string[]>([]);

  protected readonly fullName = signal('');
  protected readonly email = signal('');
  protected readonly password = signal('');
  protected readonly program = signal('');
  protected readonly interests = signal<string[]>([]);
  protected readonly preferences = signal('');

  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.auth.interests().subscribe({
      next: list => this.subjects.set(list),
      error: err => this.error.set(errorMessage(err))
    });
  }

  protected submit(): void {
    if (!this.program()) {
      this.error.set('Please choose your study program.');
      return;
    }
    if (this.interests().length < 2) {
      this.error.set('Please choose at least 2 subjects, so we can recommend books.');
      return;
    }
    this.loading.set(true);
    this.error.set(null);
    this.auth.register({
      fullName: this.fullName(),
      email: this.email(),
      password: this.password(),
      program: this.program(),
      interests: this.interests(),
      preferences: this.preferences()
    }).subscribe({
      next: () => this.router.navigateByUrl('/'),
      error: err => {
        this.error.set(errorMessage(err));
        this.loading.set(false);
      }
    });
  }
}