package com.recoia.catalog.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    private String author;
    private String genre;

    @Column(length = 2000)
    private String description;

    /** Keywords separated by ";" e.g. "space;politics;desert". */
    private String tags;

    private Integer publicationYear;
    private Integer pages;

    /** URL shown in the app (external picture, or /api/books/{id}/image after an upload). */
    private String imageUrl;

    /** Name of the cover image file on disk (null if no upload). */
    private String imageFile;

    /** Name of the PDF file of the book on disk (null if the library has no PDF of it). */
    private String pdfFile;

    private LocalDateTime createdAt;
}