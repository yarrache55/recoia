package com.recoia.recommendation.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * One question asked to Biblio, for the admin dashboard "Questions to Biblio".
 *
 * PRIVACY: the questions of the students are confidential.
 * We do NOT store who asked, nor what was asked: only the type, the model and the date.
 * The admin can count the questions, never read them.
 */
@Entity
@Data @NoArgsConstructor @AllArgsConstructor
public class ChatLog {

    public enum Type { ASK, WHY }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private Type type;

    /** The AI model that answered (gemini-flash-latest or llama3.2 (backup)). */
    private String model;

    private LocalDateTime createdAt;
}
