package com.recoia.recommendation.services;

import com.recoia.grpc.activity.ActivityServiceGrpc;
import com.recoia.grpc.activity.RatingMessage;
import com.recoia.grpc.activity.StudentActivity;
import com.recoia.grpc.activity.StudentActivityRequest;
import com.recoia.grpc.catalog.BookMessage;
import com.recoia.grpc.catalog.CatalogServiceGrpc;
import com.recoia.grpc.catalog.ListBooksRequest;
import com.recoia.recommendation.ai.ChatModelClient;
import com.recoia.recommendation.ai.EmbeddingClient;
import com.recoia.recommendation.ai.VectorMath;
import com.recoia.recommendation.clients.UserClient;
import com.recoia.recommendation.clients.UserProfile;
import com.recoia.recommendation.dtos.ChatDtos.BookSuggestion;
import com.recoia.recommendation.dtos.ChatDtos.ChatResponse;
import com.recoia.recommendation.entities.ChatLog;
import com.recoia.recommendation.repositories.ChatLogRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * BIBLIO, THE LIBRARY CHATBOT — technique called RAG (Retrieval-Augmented Generation).
 *
 * 1. RETRIEVAL : the question is turned into a vector (same embeddings as the recommendations)
 *                and we keep the 5 closest books of the library.
 * 2. AUGMENTED : we build a prompt with the student's profile + those 5 books + the question.
 * 3. GENERATION: a chat model (llama3.2 with Ollama) writes the answer,
 *                with the rule "only talk about the books in the list".
 *
 * => Biblio cannot invent books: it only knows the books we gave it.
 *
 * Two features:
 *  - ask(...) : "A short book to start machine learning?"  (search by description)
 *  - why(...) : "Why is this book recommended to me?"      (explain a recommendation)
 */
@Service
public class ChatService {

    private static final int TOP_BOOKS = 5;
    private static final int MAX_QUESTION_LENGTH = 500;

    private static final String SYSTEM_PROMPT = """
            You are Biblio, the friendly assistant of a university library.
            Rules:
            - Only talk about books from the LIBRARY BOOKS list given in the message. Never invent a book or an author.
            - If no book in the list fits the question, say it honestly and suggest another way to search.
            - When you explain why a book suits the student, use the student's interests, study program,
              preferences and the books they liked.
            - Answer in the same language as the student's question.
            - Be short and friendly: maximum 120 words, no tables.
            """;

    private final UserClient userClient;
    private final CatalogServiceGrpc.CatalogServiceBlockingStub catalogStub;
    private final ActivityServiceGrpc.ActivityServiceBlockingStub activityStub;
    private final EmbeddingClient embeddingClient;
    private final EmbeddingStore embeddingStore;
    private final ChatModelClient chatModelClient;
    private final ChatLogRepository chatLogRepository;

    public ChatService(UserClient userClient,
                       CatalogServiceGrpc.CatalogServiceBlockingStub catalogStub,
                       ActivityServiceGrpc.ActivityServiceBlockingStub activityStub,
                       EmbeddingClient embeddingClient,
                       EmbeddingStore embeddingStore,
                       ChatModelClient chatModelClient,
                       ChatLogRepository chatLogRepository) {
        this.userClient = userClient;
        this.catalogStub = catalogStub;
        this.activityStub = activityStub;
        this.embeddingClient = embeddingClient;
        this.embeddingStore = embeddingStore;
        this.chatModelClient = chatModelClient;
        this.chatLogRepository = chatLogRepository;
    }

    // ------------------------------------------------------------------ feature 1: search by description

    public ChatResponse ask(Long studentId, String question) {
        if (question == null || question.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The message is empty");
        }
        if (question.length() > MAX_QUESTION_LENGTH) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The message is too long (max 500 characters)");
        }
        StudentContext ctx = loadContext(studentId);

        List<ScoredBook> found = searchBooks(question, ctx.books());                        // 1. retrieval
        String prompt = buildPrompt(ctx, found.stream().map(ScoredBook::book).toList(), question); // 2. augmented
        ChatModelClient.Answer answer = chatModelClient.generate(SYSTEM_PROMPT, prompt);    // 3. generation
        log(ChatLog.Type.ASK, answer.model());

        List<BookSuggestion> suggestions = found.stream()
                .map(s -> suggestion(s.book(), (int) Math.round(Math.max(0, s.score()) * 100)))
                .toList();
        return new ChatResponse(answer.text(), suggestions, answer.model());
    }

    // ------------------------------------------------------------------ feature 2: explain a recommendation

    public ChatResponse why(Long studentId, Long bookId, String language) {
        StudentContext ctx = loadContext(studentId);
        BookMessage book = ctx.books().stream()
                .filter(b -> b.getId() == bookId)
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Book " + bookId + " not found"));

        String question = whyQuestion(book.getTitle(), language);
        String prompt = buildPrompt(ctx, List.of(book), question);
        ChatModelClient.Answer answer = chatModelClient.generate(SYSTEM_PROMPT, prompt);
        log(ChatLog.Type.WHY, answer.model());

        return new ChatResponse(answer.text(), List.of(suggestion(book, null)), answer.model());
    }

    // ------------------------------------------------------------------ helpers

    /** The "why" question in the student's language, so the model answers in that language. */
    private String whyQuestion(String title, String language) {
        String lang = language == null ? "en" : language.toLowerCase();
        if (lang.startsWith("fr")) {
            return "Pourquoi le livre \"" + title + "\" m'est-il recommandé ? "
                    + "Explique en 2 ou 3 phrases, en français, à partir de mon profil.";
        }
        if (lang.startsWith("ar")) {
            return "لماذا يُنصح لي بكتاب \"" + title + "\"؟ "
                    + "اشرح في جملتين أو ثلاث باللغة العربية، اعتمادًا على ملفي الشخصي.";
        }
        return "Why is the book \"" + title + "\" recommended to me? "
                + "Explain in 2 or 3 sentences, using my profile.";
    }

    /** Profile (Feign), all books (gRPC) and the titles of the books the student liked (gRPC). */
    private StudentContext loadContext(Long studentId) {
        UserProfile profile = userClient.getProfile(studentId);
        List<BookMessage> books = catalogStub.withDeadlineAfter(5, TimeUnit.SECONDS)
                .listBooks(ListBooksRequest.getDefaultInstance())
                .getBooksList();
        StudentActivity activity = activityStub.withDeadlineAfter(5, TimeUnit.SECONDS)
                .getStudentActivity(StudentActivityRequest.newBuilder().setStudentId(studentId).build());

        Set<Long> likedIds = new LinkedHashSet<>(activity.getFavoriteBookIdsList());
        for (RatingMessage r : activity.getRatingsList()) {
            if (r.getStars() >= 4) likedIds.add(r.getBookId());
        }
        List<String> likedTitles = books.stream()
                .filter(b -> likedIds.contains(b.getId()))
                .map(BookMessage::getTitle)
                .limit(6)
                .toList();
        return new StudentContext(profile, books, likedTitles);
    }

    /** RETRIEVAL: the 5 books closest in meaning to the question. */
    private List<ScoredBook> searchBooks(String question, List<BookMessage> books) {
        Map<Long, float[]> vectors = embeddingStore.bookVectors(books);
        float[] questionVector = embeddingClient.embed(List.of(question)).get(0);
        return books.stream()
                .filter(b -> vectors.containsKey(b.getId()))
                .map(b -> new ScoredBook(b, VectorMath.cosine(questionVector, vectors.get(b.getId()))))
                .sorted(Comparator.comparingDouble(ScoredBook::score).reversed())
                .limit(TOP_BOOKS)
                .toList();
    }

    /** AUGMENTED: the text given to the chat model. */
    private String buildPrompt(StudentContext ctx, List<BookMessage> libraryBooks, String question) {
        UserProfile p = ctx.profile();
        StringBuilder sb = new StringBuilder();
        sb.append("STUDENT\n");
        sb.append("- Name: ").append(Objects.toString(p.fullName(), "student")).append('\n');
        sb.append("- Study program: ").append(Objects.toString(p.program(), "unknown")).append('\n');
        sb.append("- Interests: ").append(p.interests() == null || p.interests().isEmpty()
                ? "none given" : String.join(", ", p.interests())).append('\n');
        sb.append("- Preferences: ").append(Objects.toString(p.preferences(), "none")).append('\n');
        sb.append("- Books they liked: ").append(ctx.likedTitles().isEmpty()
                ? "none yet" : String.join("; ", ctx.likedTitles())).append("\n\n");

        sb.append("LIBRARY BOOKS (the only books you may talk about)\n");
        int i = 1;
        for (BookMessage b : libraryBooks) {
            sb.append(i++).append(". \"").append(b.getTitle()).append("\" by ").append(b.getAuthor())
                    .append(" (").append(b.getGenre());
            if (b.getPublicationYear() > 0) sb.append(", ").append(b.getPublicationYear());
            if (b.getPages() > 0) sb.append(", ").append(b.getPages()).append(" pages");
            sb.append("). ").append(b.getDescription()).append('\n');
        }

        sb.append("\nQUESTION\n").append(question.trim());
        return sb.toString();
    }

    /**
     * Counts the question for the admin dashboard.
     * Privacy: neither the student nor the text of the question is saved.
     */
    private void log(ChatLog.Type type, String model) {
        chatLogRepository.save(new ChatLog(null, type, model, LocalDateTime.now()));
    }

    private BookSuggestion suggestion(BookMessage b, Integer matchPercent) {
        return new BookSuggestion(b.getId(), b.getTitle(), b.getAuthor(),
                b.getImageUrl().isEmpty() ? null : b.getImageUrl(), matchPercent);
    }

    private record StudentContext(UserProfile profile, List<BookMessage> books, List<String> likedTitles) {}

    private record ScoredBook(BookMessage book, double score) {}
}
