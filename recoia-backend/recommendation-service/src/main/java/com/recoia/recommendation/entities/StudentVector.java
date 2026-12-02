package com.recoia.recommendation.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * The AI vector of a student's profile (interests + program + preferences) for one model.
 * id = "<model>:<studentId>". Recomputed only when the profile text changes.
 */
@Entity
@Data @NoArgsConstructor @AllArgsConstructor
public class StudentVector {

    @Id
    private String id;

    private Long studentId;
    private String model;
    private String textHash;

    @Convert(converter = VectorConverter.class)
    @Column(length = 40000)
    private float[] vector;
}
