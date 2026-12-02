package com.recoia.catalog.dtos;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public final class BookDtos {

    private BookDtos() {}

    /** Body of POST/PUT /api/books (admin). */
    public record BookRequest(
            @NotBlank String title,
            @NotBlank String author,
            @NotBlank String genre,
            String description,
            List<String> tags,
            Integer publicationYear,
            Integer pages,
            String imageUrl) {}

    /** What we return to the client (REST and GraphQL). */
    public record BookResponse(
            Long id,
            String title,
            String author,
            String genre,
            String description,
            List<String> tags,
            Integer publicationYear,
            Integer pages,
            String imageUrl,
            boolean hasPdf) {}

    /** One page of results (GraphQL type BookPage). */
    public record BookPage(
            List<BookResponse> content,
            int totalElements,
            int totalPages,
            int page) {}

    /** Result of a CSV import. */
    public record ImportResult(int imported, int skipped, List<String> errors) {}
}