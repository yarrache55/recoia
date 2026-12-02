package com.recoia.activity;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Business service n°3: what the students DO.
 * Views, ratings (1-5 stars), favorites and feedback on recommendations.
 * - REST : used by the Angular app (+ admin dashboard statistics)
 * - gRPC : used by recommendation-service to read a student's activity
 */
@SpringBootApplication
public class ActivityServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ActivityServiceApplication.class, args);
    }
}
