import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { errorMessage } from '../../core/auth.interceptor';
import { APP_NAME } from '../../branding';

@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink],
  templateUrl: './login.html',
  styleUrl: './auth-page.css'
})
export class Login {
  private auth = inject(AuthService);
  private router = inject(Router);

  protected readonly appName = APP_NAME;
  protected readonly email = signal('');
  protected readonly password = signal('');
  protected readonly loading = signal(false);
  protected readonly error = signal<string | null>(null);

  protected submit(): void {
    this.loading.set(true);
    this.error.set(null);
    this.auth.login(this.email(), this.password()).subscribe({
      next: res => this.router.navigateByUrl(res.user.role === 'ADMIN' ? '/admin' : '/'),
      error: err => {
        this.error.set(errorMessage(err, 'Wrong email or password'));
        this.loading.set(false);
      }
    });
  }
}
