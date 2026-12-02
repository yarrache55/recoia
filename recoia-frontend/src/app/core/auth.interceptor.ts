import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/**
 * Runs before EVERY HTTP request:
 * 1. adds "Authorization: Bearer <token>" (checked by the gateway's AuthFilter)
 * 2. if the gateway answers 401 (token missing or expired) -> back to the login page
 */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const token = auth.token();

  const request = token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;

  return next(request).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status === 401 && !req.url.startsWith('/api/auth/')) {
        auth.logout();
      }
      return throwError(() => error);
    })
  );
};

/** Reads the error message sent by Spring Boot ({"message": "..."}), for the screens. */
export function errorMessage(error: unknown, fallback = 'Something went wrong. Please try again.'): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) return 'The server does not answer. Is the gateway (port 8080) running?';
    const message = error.error?.message;
    if (typeof message === 'string' && message.length > 0) return message;
  }
  return fallback;
}
