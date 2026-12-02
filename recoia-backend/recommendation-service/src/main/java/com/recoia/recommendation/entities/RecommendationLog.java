package com.recoia.recommendation.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Each time a book is recommended to a student (for the admin dashboard "most recommended"). */
@Entity
@Data @NoArgsConstructor @AllArgsConstructor
public class RecommendationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long studentId;
    private Long bookId;
    private String bookTitle;
    private double score;
    private LocalDateTime createdAt;
}
