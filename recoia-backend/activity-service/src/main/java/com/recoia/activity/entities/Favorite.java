package com.recoia.activity.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** A book in the student's favorites ("ajouter aux favoris"). */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"studentId", "bookId"}))
@Data @NoArgsConstructor @AllArgsConstructor
public class Favorite {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long studentId;
    private Long bookId;
    private LocalDateTime addedAt;
}
