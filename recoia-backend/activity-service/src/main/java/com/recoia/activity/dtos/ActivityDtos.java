package com.recoia.activity.dtos;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public final class ActivityDtos {

    private ActivityDtos() {}

    // ----- requests -----
    public record ViewRequest(@NotNull Long bookId) {}

    public record RatingRequest(@NotNull Long bookId, @Min(1) @Max(5) int stars) {}

    public record FavoriteRequest(@NotNull Long bookId) {}

    public record FeedbackRequest(@NotNull Long bookId, boolean accepted) {}

    // ----- responses -----
    public record RatingResponse(Long bookId, int stars) {}

    /** Everything the detail page of a book needs to know. */
    public record BookActivityResponse(
            Long bookId,
            Double averageRating,
            long ratingCount,
            long viewCount,
            Integer myRating,
            boolean favorite) {}

    /** Admin dashboard. */
    public record BookCount(Long bookId, long count) {}

    public record BookAverage(Long bookId, double average, long count) {}

    public record StatsResponse(
            long totalViews,
            long totalRatings,
            long totalFavorites,
            long activeStudents,
            long acceptedRecommendations,
            long rejectedRecommendations,
            List<BookCount> mostViewed,
            List<BookAverage> topRated) {}
}
