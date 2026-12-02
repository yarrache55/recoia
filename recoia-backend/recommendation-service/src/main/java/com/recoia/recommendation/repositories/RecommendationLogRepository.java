package com.recoia.recommendation.repositories;

import com.recoia.recommendation.entities.RecommendationLog;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface RecommendationLogRepository extends JpaRepository<RecommendationLog, Long> {

    /** Each row = [bookId, bookTitle, count]. */
    @Query("""
            select l.bookId, l.bookTitle, count(l) from RecommendationLog l
            group by l.bookId, l.bookTitle
            order by count(l) desc
            """)
    List<Object[]> mostRecommended(Pageable pageable);
}
