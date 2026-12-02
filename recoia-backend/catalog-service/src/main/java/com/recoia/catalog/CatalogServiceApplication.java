package com.recoia.catalog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Business service n°2: the catalog of library books.
 * - REST    : admin CRUD, CSV import, cover image upload
 * - GraphQL : flexible search / exploration for the students
 * - gRPC    : fast internal access for recommendation-service
 */
@SpringBootApplication
public class CatalogServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CatalogServiceApplication.class, args);
    }
}
