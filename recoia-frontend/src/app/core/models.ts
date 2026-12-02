/**
 * TypeScript interfaces = the shape of the JSON sent by the backend.
 * They match the Java DTOs (records) of each microservice.
 */

// ---------- user-service ----------
export interface User {
  id: number;
  fullName: string;
  email: string;
  role: 'STUDENT' | 'ADMIN';
  program: string | null;
  interests: string[];
  preferences: string | null;
  avatarUrl: string | null;
}

export interface AuthResponse {
  token: string;
  user: User;
}

export interface RegisterRequest {
  fullName: string;
  email: string;
  password: string;
  program: string;
  interests: string[];
  preferences: string;
}

// ---------- catalog-service ----------
export interface Book {
  id: number;
  title: string;
  author: string;
  genre: string;
  description: string | null;
  tags: string[];
  publicationYear: number | null;
  pages: number | null;
  imageUrl: string | null;
}

export interface BookPage {
  content: Book[];
  totalElements: number;
  totalPages: number;
  page: number;
}

export interface BookRequest {
  title: string;
  author: string;
  genre: string;
  description: string;
  tags: string[];
  publicationYear: number | null;
  pages: number | null;
  imageUrl?: string | null;
}

export interface ImportResult {
  imported: number;
  skipped: number;
  errors: string[];
}

// ---------- activity-service ----------
export interface BookActivity {
  bookId: number;
  averageRating: number | null;
  ratingCount: number;
  viewCount: number;
  myRating: number | null;
  favorite: boolean;
}

export interface ActivityStats {
  totalViews: number;
  totalRatings: number;
  totalFavorites: number;
  activeStudents: number;
  acceptedRecommendations: number;
  rejectedRecommendations: number;
  mostViewed: { bookId: number; count: number }[];
  topRated: { bookId: number; average: number; count: number }[];
}

// ---------- recommendation-service ----------
export interface Recommendation {
  bookId: number;
  title: string;
  author: string;
  genre: string;
  imageUrl: string | null;
  matchPercent: number;
  reason: string;
}

export interface RecommendationStats {
  totalRecommendations: number;
  chatQuestionsLast30Days: number;
  aiModel: string;
  mostRecommended: { bookId: number; title: string; count: number }[];
}

export interface BookSuggestion {
  bookId: number;
  title: string;
  author: string;
  imageUrl: string | null;
  matchPercent: number | null;
}

export interface ChatResponse {
  answer: string;
  books: BookSuggestion[];
  model: string;
}
