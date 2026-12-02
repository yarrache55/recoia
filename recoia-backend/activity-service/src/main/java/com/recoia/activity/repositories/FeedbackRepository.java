package com.recoia.activity.repositories;

import com.recoia.activity.entities.RecommendationFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FeedbackRepository extends JpaRepository<RecommendationFeedback, Long> {

    List<RecommendationFeedback> findByStudentId(Long studentId);

    Optional<RecommendationFeedback> findByStudentIdAndBookId(Long studentId, Long bookId);

    long countByAccepted(boolean accepted);
}
