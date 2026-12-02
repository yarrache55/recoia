package com.recoia.activity.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * The student said if a recommendation suits him or not ("Retour").
 * accepted = true  -> thumbs up
 * accepted = false -> thumbs down (the book will not be recommended again)
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"studentId", "bookId"}))
@Data @NoArgsConstructor @AllArgsConstructor
public class RecommendationFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long studentId;
    private Long bookId;
    private boolean accepted;
    private LocalDateTime createdAt;
}
