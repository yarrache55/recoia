package com.recoia.activity.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** A student gives 1 to 5 stars to a book ("noter"). One rating per student and book. */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"studentId", "bookId"}))
@Data @NoArgsConstructor @AllArgsConstructor
public class Rating {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long studentId;
    private Long bookId;
    private int stars;
    private LocalDateTime ratedAt;
}
