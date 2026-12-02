package com.recoia.recommendation.web;

import com.recoia.recommendation.ai.AiUnavailableException;
import feign.FeignException;
import io.grpc.StatusRuntimeException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientException;

import java.util.Map;

/**
 * Clear error messages when another service (or Gemini) is not available,
 * instead of a generic "500 Internal Server Error".
 */
@RestControllerAdvice
public class ErrorHandler {

    @ExceptionHandler(StatusRuntimeException.class)
    public ResponseEntity<Map<String, String>> grpc(StatusRuntimeException e) {
        return error("catalog-service or activity-service is not reachable (gRPC): " + e.getStatus().getCode());
    }

    @ExceptionHandler(FeignException.class)
    public ResponseEntity<Map<String, String>> feign(FeignException e) {
        return error("user-service is not reachable or the student does not exist (HTTP " + e.status() + ")");
    }

    @ExceptionHandler(AiUnavailableException.class)
    public ResponseEntity<Map<String, String>> ai(AiUnavailableException e) {
        return error(e.getMessage());
    }

    @ExceptionHandler(RestClientException.class)
    public ResponseEntity<Map<String, String>> http(RestClientException e) {
        return error("An external service did not answer: " + e.getMessage());
    }

    private ResponseEntity<Map<String, String>> error(String message) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("message", message));
    }
}
