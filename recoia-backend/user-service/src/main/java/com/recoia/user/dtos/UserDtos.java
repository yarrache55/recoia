package com.recoia.user.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * DTOs (Data Transfer Objects): what the API receives and returns.
 * We never send the JPA entity directly (it contains the password hash!).
 * Java "records" = small immutable classes with getters generated automatically.
 */
public final class UserDtos {

    private UserDtos() {}

    public record RegisterRequest(
            @NotBlank String fullName,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6) String password,
            String program,
            List<String> interests,
            String preferences) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {}

    public record ProfileUpdateRequest(
            String fullName,
            String program,
            List<String> interests,
            String preferences,
            String avatarUrl) {}

    public record UserResponse(
            Long id,
            String fullName,
            String email,
            String role,
            String program,
            List<String> interests,
            String preferences,
            String avatarUrl) {}

    public record AuthResponse(String token, UserResponse user) {}
}
