package com.recoia.recommendation.ai;

/** Neither Gemini nor Ollama can compute vectors. */
public class AiUnavailableException extends RuntimeException {

    public AiUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
