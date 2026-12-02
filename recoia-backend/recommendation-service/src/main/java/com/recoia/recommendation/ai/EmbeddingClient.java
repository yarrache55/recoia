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
 * THE AI PART (1/2): embeddings.
 * An "embedding" model transforms a text into a vector (a list of numbers).
 * Two texts with a similar meaning give two vectors pointing in a similar direction.
 * Example: "neural networks and gradient descent" is close to "machine learning",
 *          and far from "French Revolution".
 *
 * Model: nomic-embed-text, running LOCALLY with Ollama (http://localhost:11434).
 * No internet, no API key, no quota: the AI runs on the computer.
 */
@Component
public class EmbeddingClient {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingClient.class);

    private final RestClient ollamaClient;
    private final String ollamaUrl;
    private final String model;

    public EmbeddingClient(@Value("${recoia.ollama.url}") String ollamaUrl,
                           @Value("${recoia.ollama.model}") String model) {
        this.ollamaUrl = ollamaUrl;
        this.model = model;
        SimpleClientHttpRequestFactory timeouts = new SimpleClientHttpRequestFactory();
        timeouts.setConnectTimeout(3_000);
        timeouts.setReadTimeout(120_000); // the first call loads the model in memory: can be slow
        this.ollamaClient = RestClient.builder().baseUrl(ollamaUrl).requestFactory(timeouts).build();
        log.info("AI: embeddings with Ollama ({} at {})", model, ollamaUrl);
    }

    /** Name of the model (saved with each vector). */
    public String modelName() {
        return model;
    }

    /** Text for the admin dashboard. */
    public String describe() {
        return "Ollama (" + model + ") · local";
    }

    /**
     * One vector per text, in the same order.
     *
     * POST http://localhost:11434/api/embed
     * Body:   {"model":"nomic-embed-text","input":["text 1","text 2"]}
     * Answer: {"embeddings":[[0.01, ...],[0.02, ...]]}
     */
    public List<float[]> embed(List<String> texts) {
        if (texts.isEmpty()) return List.of();
        try {
            OllamaResponse response = ollamaClient.post()
                    .uri("/api/embed")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("model", model, "input", texts))
                    .retrieve()
                    .body(OllamaResponse.class);
            if (response == null || response.embeddings() == null || response.embeddings().size() != texts.size()) {
                throw new IllegalStateException("Unexpected answer from Ollama");
            }
            return response.embeddings().stream().map(EmbeddingClient::toArray).toList();
        } catch (RestClientException | IllegalStateException e) {
            throw new AiUnavailableException("The AI does not answer: is Ollama running at " + ollamaUrl
                    + "? (and did you run 'ollama pull " + model + "'?)", e);
        }
    }

    private static float[] toArray(List<Float> values) {
        float[] array = new float[values.size()];
        for (int i = 0; i < array.length; i++) array[i] = values.get(i);
        return array;
    }

    /** JSON answer of Ollama (only the field we use). */
    public record OllamaResponse(List<List<Float>> embeddings) {}
}