package com.recoia.recommendation.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The AI vector of one book for one model, saved so each model is called only ONCE per book.
 * id = "<model>:<bookId>", e.g. "gemini-embedding-001:12" and "nomic-embed-text:12"
 * -> the Gemini and the Ollama vectors of the same book are both kept.
 * textHash changes when the book text changes -> the vector is recomputed.
 */
@Entity
@Data @NoArgsConstructor @AllArgsConstructor
public class BookVector {

    @Id
    private String id;

    private Long bookId;
    private String model;
    private String textHash;

    @Convert(converter = VectorConverter.class)
    @Column(length = 40000)
    private float[] vector;
}
