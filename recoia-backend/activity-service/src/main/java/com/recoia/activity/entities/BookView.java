package com.recoia.activity.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** A student opened the detail page of a book ("consulter"). */
@Entity
@Data @NoArgsConstructor @AllArgsConstructor
public class BookView {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long studentId;
    private Long bookId;
    private LocalDateTime viewedAt;
}
