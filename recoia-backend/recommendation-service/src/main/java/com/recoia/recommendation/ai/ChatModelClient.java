package com.recoia.recommendation.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

/**
 * THE AI PART (2/2): text generation for the Biblio chatbot.
 * (a "chat model" writes sentences; an "embedding model" only produces vectors)
 *
 * Model: llama3.2, running LOCALLY with Ollama. No internet, no API key, no quota.
 */
@Component
public class ChatModelClient {

    private static final Logger log = LoggerFactory.getLogger(ChatModelClient.class);

    /** The answer and the model that wrote it (shown in the app). */
    public record Answer(String text, String model) {}

    private final RestClient ollamaClient;
    private final String ollamaUrl;
    private final String model;

    public ChatModelClient(@Value("${recoia.ollama.url}") String ollamaUrl,
                           @Value("${recoia.ollama.chat-model}") String model) {
        this.ollamaUrl = ollamaUrl;
        this.model = model;
        SimpleClientHttpRequestFactory timeouts = new SimpleClientHttpRequestFactory();
        timeouts.setConnectTimeout(3_000);
        timeouts.setReadTimeout(180_000); // a local model can be slow on a laptop
        this.ollamaClient = RestClient.builder().baseUrl(ollamaUrl).requestFactory(timeouts).build();
        log.info("AI: Biblio chat with Ollama ({} at {})", model, ollamaUrl);
    }

    /**
     * @param systemPrompt the rules of the assistant
     * @param userPrompt   the context (student + library books) and the question
     *
     * POST http://localhost:11434/api/chat
     * Body:   {"model":"llama3.2","stream":false,"messages":[{"role":"system",...},{"role":"user",...}]}
     * Answer: {"message":{"role":"assistant","content":"..."}}
     */
    public Answer generate(String systemPrompt, String userPrompt) {
        Map<String, Object> body = Map.of(
                "model", model,
                "stream", false,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)));
        try {
            OllamaResponse response = ollamaClient.post()
                    .uri("/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(OllamaResponse.class);
            if (response == null || response.message() == null || response.message().content() == null
                    || response.message().content().isBlank()) {
                throw new IllegalStateException("Empty answer from Ollama");
            }
            return new Answer(response.message().content().trim(), model);
        } catch (RestClientException | IllegalStateException e) {
            throw new AiUnavailableException("Biblio cannot answer: is Ollama running at " + ollamaUrl
                    + "? (and did you run 'ollama pull " + model + "'?)", e);
        }
    }

    /** JSON answer of Ollama (only the fields we use). */
    public record OllamaResponse(OllamaMessage message) {}

    public record OllamaMessage(String role, String content) {}
}