package com.recoia.recommendation.services;

import com.recoia.grpc.activity.ActivityServiceGrpc;
import com.recoia.grpc.activity.FeedbackMessage;
import com.recoia.grpc.activity.RatingMessage;
import com.recoia.grpc.activity.StudentActivity;
import com.recoia.grpc.activity.StudentActivityRequest;
import com.recoia.grpc.catalog.BookMessage;
import com.recoia.grpc.catalog.CatalogServiceGrpc;
import com.recoia.grpc.catalog.ListBooksRequest;
import com.recoia.recommendation.ai.EmbeddingClient;
import com.recoia.recommendation.ai.VectorMath;
import com.recoia.recommendation.clients.UserClient;
import com.recoia.recommendation.clients.UserProfile;
import com.recoia.recommendation.dtos.RecommendationDtos.*;
import com.recoia.recommendation.entities.RecommendationLog;
import com.recoia.recommendation.repositories.ChatLogRepository;
import com.recoia.recommendation.repositories.RecommendationLogRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * HOW A RECOMMENDATION IS COMPUTED (for one student)
 *
 * 1. Collect the data
 *    - profile  (user-service, REST/Feign)
 *    - books    (catalog-service, gRPC)
 *    - activity (activity-service, gRPC)
 *
 * 2. Get the AI vectors of the profile and of every book (Ollama, nomic-embed-text).
 *
 * 3. Build the student's "taste" vector from his activity:
 *       rating 5 stars -> +2 | 4 -> +1 | 3 -> 0 | 2 -> -1 | 1 -> -2
 *       favorite       -> +2
 *       accepted reco  -> +1.5
 *       viewed         -> +0.2
 *
 * 4. Score every book he has not rated / favorited / answered yet:
 *       score = 0.55 * similarity(profile, book) + 0.45 * similarity(taste, book)
 *             - 0.25 * similarity(closest rejected book, book)
 *    (no activity yet -> score = similarity(profile, book))
 *
 * 5. Sort, keep the best ones, explain why, and log them for the dashboard.
 *
 * Feedback loop: a thumbs down adds a penalty to similar books,
 * a thumbs up adds weight to the taste vector => the next list changes.
 */
@Service
public class RecommendationService {

    private static final double PROFILE_WEIGHT = 0.55;
    private static final double TASTE_WEIGHT = 0.45;
    private static final double REJECT_PENALTY = 0.25;

    private final UserClient userClient;
    private final CatalogServiceGrpc.CatalogServiceBlockingStub catalogStub;
    private final ActivityServiceGrpc.ActivityServiceBlockingStub activityStub;
    private final EmbeddingStore embeddingStore;
    private final EmbeddingClient embeddingClient;
    private final RecommendationLogRepository logRepository;
    private final ChatLogRepository chatLogRepository;

    public RecommendationService(UserClient userClient,
                                 CatalogServiceGrpc.CatalogServiceBlockingStub catalogStub,
                                 ActivityServiceGrpc.ActivityServiceBlockingStub activityStub,
                                 EmbeddingStore embeddingStore,
                                 EmbeddingClient embeddingClient,
                                 RecommendationLogRepository logRepository,
                                 ChatLogRepository chatLogRepository) {
        this.userClient = userClient;
        this.catalogStub = catalogStub;
        this.activityStub = activityStub;
        this.embeddingStore = embeddingStore;
        this.embeddingClient = embeddingClient;
        this.logRepository = logRepository;
        this.chatLogRepository = chatLogRepository;
    }

    public List<RecommendationResponse> recommend(Long studentId, int limit) {
        // ---- 1. data from the other microservices ----
        UserProfile profile = userClient.getProfile(studentId);
        List<BookMessage> books = catalogStub.withDeadlineAfter(5, TimeUnit.SECONDS)
                .listBooks(ListBooksRequest.getDefaultInstance())
                .getBooksList();
        StudentActivity activity = activityStub.withDeadlineAfter(5, TimeUnit.SECONDS)
                .getStudentActivity(StudentActivityRequest.newBuilder().setStudentId(studentId).build());

        // ---- 2. AI vectors ----
        Map<Long, float[]> bookVectors = embeddingStore.bookVectors(books);
        float[] profileVector = embeddingStore.studentVector(profile);

        // ---- 3. taste vector ----
        Map<Long, Double> weights = new HashMap<>();
        Set<Long> liked = new HashSet<>();
        for (RatingMessage r : activity.getRatingsList()) {
            weights.merge(r.getBookId(), (double) (r.getStars() - 3), Double::sum);
            if (r.getStars() >= 4) liked.add(r.getBookId());
        }
        for (Long id : activity.getFavoriteBookIdsList()) {
            weights.merge(id, 2.0, Double::sum);
            liked.add(id);
        }
        for (Long id : activity.getViewedBookIdsList()) {
            weights.merge(id, 0.2, Double::sum);
        }
        List<float[]> rejectedVectors = new ArrayList<>();
        for (FeedbackMessage f : activity.getFeedbackList()) {
            if (f.getAccepted()) {
                weights.merge(f.getBookId(), 1.5, Double::sum);
                liked.add(f.getBookId());
            } else if (bookVectors.containsKey(f.getBookId())) {
                rejectedVectors.add(bookVectors.get(f.getBookId()));
            }
        }
        float[] tasteVector = VectorMath.weightedSum(weights, bookVectors);

        // books already rated, favorited or answered are not recommended again
        Set<Long> excluded = new HashSet<>(activity.getFavoriteBookIdsList());
        activity.getRatingsList().forEach(r -> excluded.add(r.getBookId()));
        activity.getFeedbackList().forEach(f -> excluded.add(f.getBookId()));

        // ---- 4. score every candidate ----
        Map<Long, BookMessage> booksById = new HashMap<>();
        books.forEach(b -> booksById.put(b.getId(), b));

        List<Candidate> candidates = new ArrayList<>();
        for (BookMessage book : books) {
            float[] v = bookVectors.get(book.getId());
            if (v == null || excluded.contains(book.getId())) continue;

            double profileSim = VectorMath.cosine(profileVector, v);
            double tasteSim = tasteVector == null ? 0 : VectorMath.cosine(tasteVector, v);
            double score = tasteVector == null ? profileSim : PROFILE_WEIGHT * profileSim + TASTE_WEIGHT * tasteSim;

            double closestRejected = rejectedVectors.stream()
                    .mapToDouble(r -> VectorMath.cosine(r, v)).max().orElse(0);
            score -= REJECT_PENALTY * Math.max(0, closestRejected);

            candidates.add(new Candidate(book, score, profileSim, tasteSim));
        }
        candidates.sort(Comparator.comparingDouble(Candidate::score).reversed());

        // ---- 5. result + explanation + log ----
        List<RecommendationResponse> result = new ArrayList<>();
        for (Candidate c : candidates.subList(0, Math.min(limit, candidates.size()))) {
            Reason reason = explain(c, profile, liked, bookVectors, booksById);
            int percent = (int) Math.round(Math.max(0, Math.min(1, c.score())) * 100);
            result.add(new RecommendationResponse(c.book().getId(), c.book().getTitle(), c.book().getAuthor(),
                    c.book().getGenre(), c.book().getImageUrl(), percent,
                    reason.text(), reason.type(), reason.detail()));
            logRepository.save(new RecommendationLog(null, studentId, c.book().getId(), c.book().getTitle(),
                    c.score(), LocalDateTime.now()));
        }
        return result;
    }

    /** "Because you liked X" if the taste part wins, otherwise "Matches your interests". */
    private Reason explain(Candidate c, UserProfile profile, Set<Long> liked,
                           Map<Long, float[]> vectors, Map<Long, BookMessage> booksById) {
        if (c.tasteSim() > c.profileSim() && !liked.isEmpty()) {
            float[] v = vectors.get(c.book().getId());
            Long closest = liked.stream()
                    .filter(vectors::containsKey)
                    .max(Comparator.comparingDouble(id -> VectorMath.cosine(vectors.get(id), v)))
                    .orElse(null);
            if (closest != null && booksById.containsKey(closest)) {
                String title = booksById.get(closest).getTitle();
                return new Reason("LIKED", title, "Because you liked \"" + title + "\"");
            }
        }
        List<String> interests = profile.interests() == null ? List.of() : profile.interests();
        if (interests.isEmpty()) return new Reason("POPULAR", "", "Popular choice for your profile");
        String two = String.join(", ", interests.subList(0, Math.min(2, interests.size())));
        return new Reason("INTERESTS", two, "Matches your interests: " + two);
    }

    /** Admin dashboard. */
    public RecommendationStats stats() {
        List<MostRecommended> most = logRepository.mostRecommended(PageRequest.of(0, 5)).stream()
                .map(row -> new MostRecommended((Long) row[0], (String) row[1], (Long) row[2]))
                .toList();
        long chatQuestions = chatLogRepository.countByCreatedAtAfter(LocalDateTime.now().minusDays(30));
        return new RecommendationStats(logRepository.count(), chatQuestions, embeddingClient.describe(), most);
    }

    /** Admin: compute the vectors of all books now (e.g. right after a catalog import). */
    public SyncResult syncCatalog() {
        List<BookMessage> books = catalogStub.withDeadlineAfter(5, TimeUnit.SECONDS)
                .listBooks(ListBooksRequest.getDefaultInstance())
                .getBooksList();
        Map<Long, float[]> vectors = embeddingStore.bookVectors(books);
        return new SyncResult(vectors.size(), embeddingClient.modelName());
    }

    private record Candidate(BookMessage book, double score, double profileSim, double tasteSim) {}
}
