package com.recoia.recommendation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * Business service n°4: the AI recommendations.
 * It collects data from the 3 other business services:
 *   - user-service      (REST, with OpenFeign) : interests, program, preferences
 *   - catalog-service   (gRPC)                 : all the books
 *   - activity-service  (gRPC)                 : ratings, favorites, views, feedback
 * then uses Gemini embeddings to rank the books for one student.
 */
@SpringBootApplication
@EnableFeignClients
public class RecommendationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(RecommendationServiceApplication.class, args);
    }
}
