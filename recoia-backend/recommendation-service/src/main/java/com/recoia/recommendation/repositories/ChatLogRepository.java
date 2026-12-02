package com.recoia.recommendation.repositories;

import com.recoia.recommendation.entities.ChatLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface ChatLogRepository extends JpaRepository<ChatLog, Long> {

    /** Questions asked since a date (the dashboard shows the last 30 days). */
    long countByCreatedAtAfter(LocalDateTime date);
}
