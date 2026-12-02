package com.recoia.catalog;

import com.recoia.catalog.dtos.BookDtos.ImportResult;
import com.recoia.catalog.repositories.BookRepository;
import com.recoia.catalog.services.BookService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;

/**
 * First start: imports data/books.csv (40 books) with the SAME code as the admin "Import" feature.
 * That CSV file is also a good example to show the import during the demo.
 * Only runs when recoia.demo-data=true (config-repo/application.properties):
 * with false, the library starts EMPTY and the admin adds the books.
 */
@Component
@ConditionalOnProperty(name = "recoia.demo-data", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private final BookRepository bookRepository;
    private final BookService bookService;

    public DataSeeder(BookRepository bookRepository, BookService bookService) {
        this.bookRepository = bookRepository;
        this.bookService = bookService;
    }

    @Override
    public void run(String... args) throws Exception {
        if (bookRepository.count() > 0) return;
        try (InputStream in = new ClassPathResource("data/books.csv").getInputStream()) {
            ImportResult result = bookService.importCsv(in);
            System.out.println(">>> catalog-service: " + result.imported() + " books imported");
        }
    }
}
