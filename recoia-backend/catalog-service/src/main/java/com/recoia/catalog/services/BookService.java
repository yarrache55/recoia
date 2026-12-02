package com.recoia.catalog.services;

import com.recoia.catalog.dtos.BookDtos.*;
import com.recoia.catalog.entities.Book;
import com.recoia.catalog.repositories.BookRepository;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
@Transactional
public class BookService {

    private final BookRepository bookRepository;
    private final PdfService pdfService;
    private final Path imagesDir;
    private final Path pdfDir;

    public BookService(BookRepository bookRepository, PdfService pdfService,
                       @Value("${recoia.upload-dir}") String uploadDir) throws IOException {
        this.bookRepository = bookRepository;
        this.pdfService = pdfService;
        this.imagesDir = Paths.get(uploadDir, "books").toAbsolutePath();
        this.pdfDir = Paths.get(uploadDir, "pdfs").toAbsolutePath();
        Files.createDirectories(imagesDir);
        Files.createDirectories(pdfDir);
    }

    // ---------- Read ----------

    @Transactional(readOnly = true)
    public List<BookResponse> findAll() {
        return bookRepository.findAll(Sort.by("title")).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public BookResponse findById(Long id) {
        return toResponse(getBook(id));
    }

    @Transactional(readOnly = true)
    public BookPage search(String search, String genre, int page, int size) {
        String q = (search == null || search.isBlank()) ? null : search.trim();
        String g = (genre == null || genre.isBlank()) ? null : genre;
        Page<Book> result = bookRepository.search(q, g, PageRequest.of(page, size, Sort.by("title")));
        return new BookPage(result.getContent().stream().map(this::toResponse).toList(),
                (int) result.getTotalElements(), result.getTotalPages(), page);
    }

    @Transactional(readOnly = true)
    public List<String> genres() {
        return bookRepository.findAllGenres();
    }

    // ---------- Create / Update / Delete ----------

    public BookResponse create(BookRequest request) {
        Book book = new Book();
        copy(request, book);
        book.setCreatedAt(LocalDateTime.now());
        return toResponse(bookRepository.save(book));
    }

    public BookResponse update(Long id, BookRequest request) {
        Book book = getBook(id);
        copy(request, book);
        return toResponse(bookRepository.save(book));
    }

    public void delete(Long id) {
        Book book = getBook(id);
        deleteImageFile(book);
        deletePdfFile(book);
        bookRepository.delete(book);
    }

    // ---------- PDF books ----------

    /**
     * The admin uploads a PDF: we create the book from it.
     * Title, author, pages and summary are read from the PDF, the first page becomes the cover.
     * The admin then checks and corrects the details (PUT /api/books/{id}).
     */
    public BookResponse createFromPdf(MultipartFile file, String genre) {
        checkPdf(file);
        if (genre == null || genre.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please choose the subject of the book");
        }
        Book book = new Book();
        book.setTitle(titleFromFileName(file.getOriginalFilename()));
        book.setAuthor("Unknown author");
        book.setGenre(genre.trim());
        book.setCreatedAt(LocalDateTime.now());
        book = bookRepository.save(book); // we need the id to name the files

        PdfService.PdfInfo info = storePdf(book, file);
        if (info.title() != null) book.setTitle(info.title());
        if (info.author() != null) book.setAuthor(info.author());
        book.setPages(info.pages());
        book.setDescription(summary(info.text()));
        return toResponse(bookRepository.save(book));
    }

    /** Adds (or replaces) the PDF of an existing book. Its cover becomes the first page of the PDF. */
    public BookResponse attachPdf(Long id, MultipartFile file) {
        checkPdf(file);
        Book book = getBook(id);
        PdfService.PdfInfo info = storePdf(book, file);
        if (book.getPages() == null) book.setPages(info.pages());
        return toResponse(bookRepository.save(book));
    }

    @Transactional(readOnly = true)
    public Path getPdfPath(Long id) {
        Book book = getBook(id);
        if (book.getPdfFile() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "The library has no PDF of this book");
        }
        return pdfDir.resolve(book.getPdfFile());
    }

    @Transactional(readOnly = true)
    public String getTitle(Long id) {
        return getBook(id).getTitle();
    }

    /** Saves the PDF on disk, draws the cover from the first page, and reads the PDF information. */
    private PdfService.PdfInfo storePdf(Book book, MultipartFile file) {
        long now = System.currentTimeMillis();
        String pdfName = book.getId() + "-" + now + ".pdf";
        String coverName = book.getId() + "-" + now + "-cover.png";
        Path pdfPath = pdfDir.resolve(pdfName);
        Path coverPath = imagesDir.resolve(coverName);
        try {
            Files.copy(file.getInputStream(), pdfPath, StandardCopyOption.REPLACE_EXISTING);
            PdfService.PdfInfo info = pdfService.readAndRenderCover(pdfPath, coverPath);
            deletePdfFile(book);   // the old files of this book, if any
            deleteImageFile(book);
            book.setPdfFile(pdfName);
            if (Files.exists(coverPath)) {
                book.setImageFile(coverName);
                book.setImageUrl("/api/books/" + book.getId() + "/image");
            }
            return info;
        } catch (IOException e) {
            deleteQuietly(pdfPath);
            deleteQuietly(coverPath);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "This PDF cannot be read (damaged file, or protected by a password)");
        }
    }

    private void checkPdf(MultipartFile file) {
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        if (file.isEmpty() || !name.endsWith(".pdf")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please send a PDF file");
        }
    }

    /** "Intro_to-Statistics.pdf" -> "Intro to Statistics" (used if the PDF has no title inside). */
    private static String titleFromFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) return "Untitled book";
        String name = fileName.replaceAll("(?i)\\.pdf$", "").replaceAll("[_\\-]+", " ").trim();
        return name.isEmpty() ? "Untitled book" : name;
    }

    /** The first ~1500 characters of the PDF text, cut at the end of a word. */
    private static String summary(String text) {
        if (text == null) return null;
        String clean = text.replaceAll("\\s+", " ").trim();
        if (clean.length() <= 1500) return clean.isEmpty() ? null : clean;
        int cut = clean.lastIndexOf(' ', 1500);
        return clean.substring(0, cut > 0 ? cut : 1500) + "…";
    }

    private void deletePdfFile(Book book) {
        if (book.getPdfFile() != null) deleteQuietly(pdfDir.resolve(book.getPdfFile()));
    }

    private static void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // not critical
        }
    }

    // ---------- Import from a CSV file ----------

    /**
     * Expected columns (first line = header):
     * title,author,genre,year,pages,tags,description,imageUrl
     * tags are separated by ";" inside their column.
     */
    public ImportResult importCsv(InputStream inputStream) {
        int imported = 0;
        int skipped = 0;
        List<String> errors = new ArrayList<>();

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .setIgnoreEmptyLines(true)
                .build();

        try (Reader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8);
             CSVParser parser = format.parse(reader)) {
            for (CSVRecord row : parser) {
                try {
                    String title = value(row, "title");
                    String author = value(row, "author");
                    String genre = value(row, "genre");
                    if (title == null || author == null || genre == null) {
                        skipped++;
                        errors.add("Line " + row.getRecordNumber() + ": title, author and genre are required");
                        continue;
                    }
                    Book book = Book.builder()
                            .title(title)
                            .author(author)
                            .genre(genre)
                            .publicationYear(toInt(value(row, "year")))
                            .pages(toInt(value(row, "pages")))
                            .tags(value(row, "tags"))
                            .description(value(row, "description"))
                            .imageUrl(value(row, "imageUrl"))
                            .createdAt(LocalDateTime.now())
                            .build();
                    // No image yet: the Angular app draws a cover until the admin uploads the real one
                    bookRepository.save(book);
                    imported++;
                } catch (Exception e) {
                    skipped++;
                    errors.add("Line " + row.getRecordNumber() + ": " + e.getMessage());
                }
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot read the CSV file: " + e.getMessage());
        }
        return new ImportResult(imported, skipped, errors);
    }

    // ---------- Cover image (multimedia) ----------

    public BookResponse uploadImage(Long id, MultipartFile file) {
        if (file.isEmpty() || file.getContentType() == null || !file.getContentType().startsWith("image/")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Please send an image file");
        }
        Book book = getBook(id);
        deleteImageFile(book);

        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String extension = original.contains(".") ? original.substring(original.lastIndexOf('.')) : ".jpg";
        String fileName = id + "-" + System.currentTimeMillis() + extension.toLowerCase();
        try {
            Files.copy(file.getInputStream(), imagesDir.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Cannot save the image");
        }
        book.setImageFile(fileName);
        book.setImageUrl("/api/books/" + id + "/image");
        return toResponse(bookRepository.save(book));
    }

    @Transactional(readOnly = true)
    public Path getImagePath(Long id) {
        Book book = getBook(id);
        if (book.getImageFile() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "This book has no uploaded image");
        }
        return imagesDir.resolve(book.getImageFile());
    }

    // ---------- Helpers ----------

    private Book getBook(Long id) {
        return bookRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book " + id + " not found"));
    }

    private void copy(BookRequest r, Book book) {
        book.setTitle(r.title());
        book.setAuthor(r.author());
        book.setGenre(r.genre());
        book.setDescription(r.description());
        book.setTags(r.tags() == null ? null : String.join(";", r.tags()));
        book.setPublicationYear(r.publicationYear());
        book.setPages(r.pages());
        if (r.imageUrl() != null && !r.imageUrl().isBlank()) {
            book.setImageUrl(r.imageUrl());
        }
    }

    private void deleteImageFile(Book book) {
        if (book.getImageFile() == null) return;
        try {
            Files.deleteIfExists(imagesDir.resolve(book.getImageFile()));
        } catch (IOException ignored) {
            // not critical
        }
    }

    public BookResponse toResponse(Book b) {
        return new BookResponse(b.getId(), b.getTitle(), b.getAuthor(), b.getGenre(), b.getDescription(),
                splitTags(b.getTags()), b.getPublicationYear(), b.getPages(), b.getImageUrl(), b.getPdfFile() != null);
    }

    public static List<String> splitTags(String tags) {
        if (tags == null || tags.isBlank()) return List.of();
        return Arrays.stream(tags.split(";")).map(String::trim).filter(t -> !t.isEmpty()).toList();
    }

    /** Returns null for a missing or empty column. */
    private static String value(CSVRecord row, String column) {
        if (!row.isMapped(column) || !row.isSet(column)) return null;
        String v = row.get(column);
        return (v == null || v.isBlank()) ? null : v.trim();
    }

    private static Integer toInt(String s) {
        return s == null ? null : Integer.valueOf(s);
    }
}