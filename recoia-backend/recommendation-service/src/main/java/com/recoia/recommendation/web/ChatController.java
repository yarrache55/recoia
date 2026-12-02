package com.recoia.recommendation.web;

import com.recoia.recommendation.dtos.ChatDtos.ChatRequest;
import com.recoia.recommendation.dtos.ChatDtos.ChatResponse;
import com.recoia.recommendation.services.ChatService;
import org.springframework.web.bind.annotation.*;

/** REST API of Biblio, the library chatbot. */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    // POST /api/chat/ask   {"message": "A short book to start machine learning?"}
    @PostMapping("/ask")
    public ChatResponse ask(@RequestHeader("X-User-Id") Long studentId, @RequestBody ChatRequest request) {
        return chatService.ask(studentId, request.message());
    }

    // GET /api/chat/why/14  -> "Why is this book recommended to me?"
    // Accept-Language (fr / en / ar) is sent by the Angular app: Biblio answers in that language.
    @GetMapping("/why/{bookId}")
    public ChatResponse why(@RequestHeader("X-User-Id") Long studentId, @PathVariable("bookId") Long bookId,
                            @RequestHeader(value = "Accept-Language", defaultValue = "en") String language) {
        return chatService.why(studentId, bookId, language);
    }
}
