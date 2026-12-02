import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { User } from './models';

/** user-service (REST): my profile + list of students for the admin. */
@Injectable({ providedIn: 'root' })
export class UserService {
  private http = inject(HttpClient);

  me(): Observable<User> {
    return this.http.get<User>('/api/users/me');
  }

  updateMe(changes: Partial<User>): Observable<User> {
    return this.http.put<User>('/api/users/me', changes);
  }

  students(): Observable<User[]> {
    return this.http.get<User[]>('/api/users');
  }
}
