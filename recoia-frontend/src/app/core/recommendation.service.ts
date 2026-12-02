import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { ChatResponse, Recommendation, RecommendationStats } from './models';

/** recommendation-service (REST): AI recommendations, Biblio chatbot, admin stats. */
@Injectable({ providedIn: 'root' })
export class RecommendationService {
  private http = inject(HttpClient);

  mine(limit = 10): Observable<Recommendation[]> {
    return this.http.get<Recommendation[]>('/api/recommendations/me', { params: { limit } });
  }

  stats(): Observable<RecommendationStats> {
    return this.http.get<RecommendationStats>('/api/recommendations/stats');
  }

  /** Admin: compute the AI vectors of the whole catalogue now (after an import). */
  syncCatalog(): Observable<{ booksWithVector: number; aiModel: string }> {
    return this.http.post<{ booksWithVector: number; aiModel: string }>('/api/recommendations/admin/sync', {});
  }

  // ---------- Biblio ----------
  ask(message: string): Observable<ChatResponse> {
    return this.http.post<ChatResponse>('/api/chat/ask', { message });
  }

  why(bookId: number): Observable<ChatResponse> {
    return this.http.get<ChatResponse>(`/api/chat/why/${bookId}`);
  }
}
