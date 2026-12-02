package com.recoia.recommendation.services;

import com.recoia.grpc.catalog.BookMessage;
import com.recoia.recommendation.ai.EmbeddingClient;
import com.recoia.recommendation.clients.UserProfile;
import com.recoia.recommendation.entities.BookVector;
import com.recoia.recommendation.entities.StudentVector;
import com.recoia.recommendation.repositories.BookVectorRepository;
import com.recoia.recommendation.repositories.StudentVectorRepository;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Gives the AI vectors of books and students, calling the model ONLY when needed:
 * a vector is reused from the database while the text has not changed.
 * => After the first run, recommendations are fast: the model is only called for new books
 *    or modified profiles.
 */
@Service
public class EmbeddingStore {

    private final EmbeddingClient embeddingClient;
    private final BookVectorRepository bookVectorRepository;
    private final StudentVectorRepository studentVectorRepository;

    public EmbeddingStore(EmbeddingClient embeddingClient, BookVectorRepository bookVectorRepository,
                          StudentVectorRepository studentVectorRepository) {
        this.embeddingClient = embeddingClient;
        this.bookVectorRepository = bookVectorRepository;
        this.studentVectorRepository = studentVectorRepository;
    }

    /** Returns bookId -> vector for all the given books (computing only the missing ones). */
    public Map<Long, float[]> bookVectors(List<BookMessage> books) {
        String model = embeddingClient.modelName();

        Map<Long, BookVector> saved = bookVectorRepository.findAllById(
                        books.stream().map(b -> id(model, b.getId())).toList())
                .stream().collect(Collectors.toMap(BookVector::getBookId, Function.identity()));

        List<BookMessage> toEmbed = new ArrayList<>();
        List<String> texts = new ArrayList<>();
        for (BookMessage book : books) {
            String text = bookText(book);
            BookVector existing = saved.get(book.getId());
            if (existing == null || !existing.getTextHash().equals(hash(text))) {
                toEmbed.add(book);
                texts.add(text);
            }
        }

        if (!toEmbed.isEmpty()) {
            List<float[]> vectors = embeddingClient.embed(texts); // ONE call for all the new books
            for (int i = 0; i < toEmbed.size(); i++) {
                Long bookId = toEmbed.get(i).getId();
                BookVector bv = new BookVector(id(model, bookId), bookId, model, hash(texts.get(i)), vectors.get(i));
                saved.put(bookId, bookVectorRepository.save(bv));
            }
        }

        Map<Long, float[]> result = new HashMap<>();
        saved.forEach((bookId, bv) -> result.put(bookId, bv.getVector()));
        return result;
    }

    /** Returns the vector of the student's profile. */
    public float[] studentVector(UserProfile profile) {
        String model = embeddingClient.modelName();
        String text = studentText(profile);
        String hash = hash(text);

        Optional<StudentVector> saved = studentVectorRepository.findById(id(model, profile.id()));
        if (saved.isPresent() && saved.get().getTextHash().equals(hash)) {
            return saved.get().getVector();
        }
        float[] vector = embeddingClient.embed(List.of(text)).get(0);
        studentVectorRepository.save(new StudentVector(id(model, profile.id()), profile.id(), model, hash, vector));
        return vector;
    }

    /** The text that represents a book for the AI. */
    static String bookText(BookMessage b) {
        return "Book: " + b.getTitle() + ". Author: " + b.getAuthor() + ". Genre: " + b.getGenre()
                + ". Topics: " + String.join(", ", b.getTagsList()) + ". " + b.getDescription();
    }

    /** The text that represents a student for the AI. */
    static String studentText(UserProfile p) {
        String interests = p.interests() == null ? "" : String.join(", ", p.interests());
        return "A university student who likes to read about: " + interests + ". "
                + "Study program: " + Objects.toString(p.program(), "unknown") + ". "
                + "Reading preferences: " + Objects.toString(p.preferences(), "none") + ".";
    }

    private static String id(String model, Long ownerId) {
        return model + ":" + ownerId;
    }

    private static String hash(String text) {
        return DigestUtils.md5DigestAsHex(text.getBytes(StandardCharsets.UTF_8));
    }
}