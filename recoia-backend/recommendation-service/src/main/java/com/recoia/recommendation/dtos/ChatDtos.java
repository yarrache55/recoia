package com.recoia.recommendation.dtos;

import java.util.List;

public final class ChatDtos {

    private ChatDtos() {}

    /** Body of POST /api/chat/ask, e.g. {"message": "A short book to start machine learning?"} */
    public record ChatRequest(String message) {}

    /** A book shown under Biblio's answer (clickable in the app). */
    public record BookSuggestion(Long bookId, String title, String author, String imageUrl, Integer matchPercent) {}

    /**
     * answer = the text written by the chat model
     * books  = the library books Biblio used to answer (found with the embeddings)
     * model  = which AI model wrote the answer
     */
    public record ChatResponse(String answer, List<BookSuggestion> books, String model) {}
}
