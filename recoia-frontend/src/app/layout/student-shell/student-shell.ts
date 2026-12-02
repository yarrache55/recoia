import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { APP_NAME } from '../../branding';

/**
 * The frame of every student page: the icon rail on the left + the current page (router-outlet).
 */
@Component({
  selector: 'app-student-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './student-shell.html',
  styleUrl: './student-shell.css'
})
export class StudentShell {
  protected readonly auth = inject(AuthService);
  protected readonly appName = APP_NAME;
  protected readonly initials = computed(() =>
    (this.auth.user()?.fullName ?? '?').split(' ').map(p => p[0]).slice(0, 2).join('').toUpperCase()
  );
}
