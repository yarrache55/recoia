package com.recoia.catalog.web;

import com.recoia.catalog.dtos.BookDtos.*;
import com.recoia.catalog.services.BookService;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * REST API of the catalog, mainly for the administrator.
 * (Write operations are admin-only: checked by the gateway.)
 */
@RestController
@RequestMapping("/api/books")
public class BookRestController {

    private final BookService bookService;

    public BookRestController(BookService bookService) {
        this.bookService = bookService;
    }

    @GetMapping
    public List<BookResponse> all() {
        return bookService.findAll();
    }

    @GetMapping("/{id}")
    public BookResponse one(@PathVariable("id") Long id) {
        return bookService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookResponse create(@Valid @RequestBody BookRequest request) {
        return bookService.create(request);
    }

    @PutMapping("/{id}")
    public BookResponse update(@PathVariable("id") Long id, @Valid @RequestBody BookRequest request) {
        return bookService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable("id") Long id) {
        bookService.delete(id);
    }

    /** Import a full catalog from a CSV file (multipart form, field name "file"). */
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ImportResult importCsv(@RequestParam("file") MultipartFile file) throws IOException {
        return bookService.importCsv(file.getInputStream());
    }

    /**
     * Add a book by uploading its PDF (multipart form: "file" = the PDF, "genre" = the subject).
     * The title, author, pages, summary and cover are read from the PDF.
     */
    @PostMapping(value = "/upload-pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public BookResponse uploadPdf(@RequestParam("file") MultipartFile file, @RequestParam("genre") String genre) {
        return bookService.createFromPdf(file, genre);
    }

    /** Add or replace the PDF of an existing book (its cover becomes the first page). */
    @PostMapping(value = "/{id}/pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BookResponse attachPdf(@PathVariable("id") Long id, @RequestParam("file") MultipartFile file) {
        return bookService.attachPdf(id, file);
    }

    /**
     * The PDF of the book, for the students (read in the browser or download).
     * Needs a token (checked by the gateway): only logged-in students can read the books.
     */
    @GetMapping("/{id}/pdf")
    public ResponseEntity<Resource> pdf(@PathVariable("id") Long id) {
        Path path = bookService.getPdfPath(id);
        String fileName = bookService.getTitle(id).replaceAll("[\\\\/:*?\"<>|]", "") + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(fileName, StandardCharsets.UTF_8).build().toString())
                .body(new FileSystemResource(path));
    }

    /** Upload a cover image (multipart form, field name "file"). */
    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BookResponse uploadImage(@PathVariable("id") Long id, @RequestParam("file") MultipartFile file) {
        return bookService.uploadImage(id, file);
    }

    /** Returns the uploaded cover image (public URL, used in <img src="...">). */
    @GetMapping("/{id}/image")
    public ResponseEntity<Resource> image(@PathVariable("id") Long id) throws IOException {
        Path path = bookService.getImagePath(id);
        String contentType = Files.probeContentType(path);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType != null ? contentType : "image/jpeg"))
                .body(new FileSystemResource(path));
    }
}