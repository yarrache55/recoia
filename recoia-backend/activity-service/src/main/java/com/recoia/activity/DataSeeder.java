package com.recoia.activity;

import com.recoia.activity.entities.BookView;
import com.recoia.activity.entities.Favorite;
import com.recoia.activity.entities.Rating;
import com.recoia.activity.entities.RecommendationFeedback;
import com.recoia.activity.repositories.BookViewRepository;
import com.recoia.activity.repositories.FavoriteRepository;
import com.recoia.activity.repositories.FeedbackRepository;
import com.recoia.activity.repositories.RatingRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;

/**
 * Random activity for the seeded students, so the dashboard and the
 * recommendations are not empty on the first start.
 * It assumes the default seed data of the other services:
 * students have ids 2..36 (id 1 = admin) and books have ids 1..40.
 * Only runs when recoia.demo-data=true (config-repo/application.properties).
 */
@Component
@ConditionalOnProperty(name = "recoia.demo-data", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private static final long FIRST_STUDENT_ID = 2;
    private static final long LAST_STUDENT_ID = 36;
    private static final int BOOK_COUNT = 40;

    private final BookViewRepository viewRepository;
    private final RatingRepository ratingRepository;
    private final FavoriteRepository favoriteRepository;
    private final FeedbackRepository feedbackRepository;

    public DataSeeder(BookViewRepository viewRepository, RatingRepository ratingRepository,
                      FavoriteRepository favoriteRepository, FeedbackRepository feedbackRepository) {
        this.viewRepository = viewRepository;
        this.ratingRepository = ratingRepository;
        this.favoriteRepository = favoriteRepository;
        this.feedbackRepository = feedbackRepository;
    }

    @Override
    public void run(String... args) {
        if (viewRepository.count() > 0) return;
        Random random = new Random(7);

        for (long studentId = FIRST_STUDENT_ID; studentId <= LAST_STUDENT_ID; studentId++) {
            List<Long> books = randomBooks(random, 4 + random.nextInt(7)); // 4 to 10 books
            for (int i = 0; i < books.size(); i++) {
                Long bookId = books.get(i);
                LocalDateTime when = LocalDateTime.now().minusDays(random.nextInt(30)).minusHours(random.nextInt(24));
                viewRepository.save(new BookView(null, studentId, bookId, when));

                if (i < 3) { // rates the first 3 viewed books
                    ratingRepository.save(new Rating(null, studentId, bookId, 1 + random.nextInt(5), when));
                }
                if (i == 0 || random.nextInt(5) == 0) {
                    favoriteRepository.save(new Favorite(null, studentId, bookId, when));
                }
            }
            if (random.nextBoolean()) { // some feedback on past recommendations
                Long bookId = (long) (1 + random.nextInt(BOOK_COUNT));
                feedbackRepository.save(new RecommendationFeedback(null, studentId, bookId,
                        random.nextInt(3) > 0, LocalDateTime.now().minusDays(random.nextInt(10))));
            }
        }
        System.out.println(">>> activity-service: random views, ratings, favorites and feedback created");
    }

    private List<Long> randomBooks(Random random, int count) {
        List<Long> all = new ArrayList<>();
        for (long id = 1; id <= BOOK_COUNT; id++) all.add(id);
        Collections.shuffle(all, random);
        return all.subList(0, count);
    }
}
