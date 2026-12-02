package com.recoia.recommendation.clients;

import java.util.List;

/** The part of the user-service JSON answer that we need (other fields are ignored). */
public record UserProfile(
        Long id,
        String fullName,
        String program,
        List<String> interests,
        String preferences) {}
