import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ActivityStats, BookActivity } from './models';

/** activity-service (REST): views, ratings, favorites, feedback on recommendations. */
@Injectable({ providedIn: 'root' })
export class ActivityService {
  private http = inject(HttpClient);

  addView(bookId: number): Observable<void> {
    return this.http.post<void>('/api/activity/views', { bookId });
  }

  rate(bookId: number, stars: number): Observable<unknown> {
    return this.http.put('/api/activity/ratings', { bookId, stars });
  }

  bookActivity(bookId: number): Observable<BookActivity> {
    return this.http.get<BookActivity>(`/api/activity/books/${bookId}`);
  }

  addFavorite(bookId: number): Observable<void> {
    return this.http.post<void>('/api/activity/favorites', { bookId });
  }

  removeFavorite(bookId: number): Observable<void> {
    return this.http.delete<void>(`/api/activity/favorites/${bookId}`);
  }

  myFavorites(): Observable<number[]> {
    return this.http.get<number[]>('/api/activity/favorites/me');
  }

  /** Thumbs up (accepted = true) or thumbs down (false) on a recommendation. */
  feedback(bookId: number, accepted: boolean): Observable<void> {
    return this.http.post<void>('/api/activity/feedback', { bookId, accepted });
  }

  /** Admin dashboard. */
  stats(): Observable<ActivityStats> {
    return this.http.get<ActivityStats>('/api/activity/stats');
  }
}
