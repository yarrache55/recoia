package com.recoia.catalog.web;

import com.recoia.catalog.dtos.BookDtos.*;
import com.recoia.catalog.services.BookService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

/**
 * GraphQL API (POST /graphql), used by the students to explore the catalog.
 * Why GraphQL here? The exploration screens need different fields
 * (a small card in the list, everything in the detail page): the client
 * chooses the fields it wants in ONE request.
 * Each method name = a field of "type Query" in schema.graphqls.
 * Test page: http://localhost:8082/graphiql
 */
@Controller
public class BookGraphQLController {

    private final BookService bookService;

    public BookGraphQLController(BookService bookService) {
        this.bookService = bookService;
    }

    @QueryMapping
    public BookPage books(@Argument("search") String search, @Argument("genre") String genre,
                          @Argument("page") Integer page, @Argument("size") Integer size) {
        int p = page == null ? 0 : page;
        int s = size == null ? 12 : Math.min(size, 100);
        return bookService.search(search, genre, p, s);
    }

    @QueryMapping
    public BookResponse book(@Argument("id") Long id) {
        return bookService.findById(id);
    }

    @QueryMapping
    public List<String> genres() {
        return bookService.genres();
    }
}
