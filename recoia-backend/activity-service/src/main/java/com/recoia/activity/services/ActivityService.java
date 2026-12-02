package com.recoia.activity.services;

import com.recoia.activity.dtos.ActivityDtos.*;
import com.recoia.activity.entities.BookView;
import com.recoia.activity.entities.Favorite;
import com.recoia.activity.entities.Rating;
import com.recoia.activity.entities.RecommendationFeedback;
import com.recoia.activity.repositories.BookViewRepository;
import com.recoia.activity.repositories.FavoriteRepository;
import com.recoia.activity.repositories.FeedbackRepository;
import com.recoia.activity.repositories.RatingRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class ActivityService {

    private final BookViewRepository viewRepository;
    private final RatingRepository ratingRepository;
    private final FavoriteRepository favoriteRepository;
    private final FeedbackRepository feedbackRepository;

    public ActivityService(BookViewRepository viewRepository, RatingRepository ratingRepository,
                           FavoriteRepository favoriteRepository, FeedbackRepository feedbackRepository) {
        this.viewRepository = viewRepository;
        this.ratingRepository = ratingRepository;
        this.favoriteRepository = favoriteRepository;
        this.feedbackRepository = feedbackRepository;
    }

    public void addView(Long studentId, Long bookId) {
        viewRepository.save(new BookView(null, studentId, bookId, LocalDateTime.now()));
    }

    /** Create the rating, or update it if the student already rated this book. */
    public RatingResponse rate(Long studentId, Long bookId, int stars) {
        Rating rating = ratingRepository.findByStudentIdAndBookId(studentId, bookId)
                .orElse(new Rating(null, studentId, bookId, stars, null));
        rating.setStars(stars);
        rating.setRatedAt(LocalDateTime.now());
        ratingRepository.save(rating);
        return new RatingResponse(bookId, stars);
    }

    @Transactional(readOnly = true)
    public List<RatingResponse> myRatings(Long studentId) {
        return ratingRepository.findByStudentId(studentId).stream()
                .map(r -> new RatingResponse(r.getBookId(), r.getStars())).toList();
    }

    public void addFavorite(Long studentId, Long bookId) {
        if (!favoriteRepository.existsByStudentIdAndBookId(studentId, bookId)) {
            favoriteRepository.save(new Favorite(null, studentId, bookId, LocalDateTime.now()));
        }
    }

    public void removeFavorite(Long studentId, Long bookId) {
        favoriteRepository.deleteByStudentIdAndBookId(studentId, bookId);
    }

    @Transactional(readOnly = true)
    public List<Long> myFavorites(Long studentId) {
        return favoriteRepository.findByStudentId(studentId).stream().map(Favorite::getBookId).toList();
    }

    /** Thumbs up / thumbs down on a recommendation (the last answer wins). */
    public void giveFeedback(Long studentId, Long bookId, boolean accepted) {
        RecommendationFeedback feedback = feedbackRepository.findByStudentIdAndBookId(studentId, bookId)
                .orElse(new RecommendationFeedback(null, studentId, bookId, accepted, null));
        feedback.setAccepted(accepted);
        feedback.setCreatedAt(LocalDateTime.now());
        feedbackRepository.save(feedback);
    }

    @Transactional(readOnly = true)
    public BookActivityResponse bookActivity(Long studentId, Long bookId) {
        Integer myRating = ratingRepository.findByStudentIdAndBookId(studentId, bookId)
                .map(Rating::getStars).orElse(null);
        return new BookActivityResponse(
                bookId,
                ratingRepository.averageForBook(bookId),
                ratingRepository.countByBookId(bookId),
                viewRepository.countByBookId(bookId),
                myRating,
                favoriteRepository.existsByStudentIdAndBookId(studentId, bookId));
    }

    /** Admin dashboard numbers. */
    @Transactional(readOnly = true)
    public StatsResponse stats() {
        List<BookCount> mostViewed = viewRepository.mostViewed(PageRequest.of(0, 5)).stream()
                .map(row -> new BookCount((Long) row[0], (Long) row[1])).toList();
        List<BookAverage> topRated = ratingRepository.topRated(PageRequest.of(0, 5)).stream()
                .map(row -> new BookAverage((Long) row[0], ((Number) row[1]).doubleValue(), (Long) row[2])).toList();

        return new StatsResponse(
                viewRepository.count(),
                ratingRepository.count(),
                favoriteRepository.count(),
                viewRepository.countActiveStudents(),
                feedbackRepository.countByAccepted(true),
                feedbackRepository.countByAccepted(false),
                mostViewed,
                topRated);
    }
}
