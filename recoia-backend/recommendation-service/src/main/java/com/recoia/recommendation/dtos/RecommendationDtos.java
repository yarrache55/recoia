package com.recoia.recommendation.dtos;

import java.util.List;

public final class RecommendationDtos {

    private RecommendationDtos() {}

    /**
     * One recommended book, with a match percentage and an explanation.
     * reason       = the explanation in English (easy to read in Postman)
     * reasonType   = LIKED | INTERESTS | POPULAR, reasonDetail = the book title or the interests
     *                -> the Angular app writes the sentence in the student's language (fr / en / ar)
     */
    public record RecommendationResponse(
            Long bookId,
            String title,
            String author,
            String genre,
            String imageUrl,
            int matchPercent,
            String reason,
            String reasonType,
            String reasonDetail) {}

    public record Reason(String type, String detail, String text) {}

    public record MostRecommended(Long bookId, String title, long count) {}

    /** chatQuestionsLast30Days = questions asked to Biblio in the last 30 days. */
    public record RecommendationStats(long totalRecommendations, long chatQuestionsLast30Days,
                                      String aiModel, List<MostRecommended> mostRecommended) {}

    public record SyncResult(int booksWithVector, String aiModel) {}
}
