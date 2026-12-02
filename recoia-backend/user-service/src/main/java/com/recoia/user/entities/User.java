package com.recoia.user.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users") // "user" is a reserved word in SQL
@Data @NoArgsConstructor @AllArgsConstructor @Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String fullName;

    @Column(unique = true, nullable = false)
    private String email;

    /** Never the real password: a BCrypt hash. */
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    private Role role;

    /** "Parcours", e.g. "Computer Science - Master 1". */
    private String program;

    /** "Centres d'intérêt", e.g. Algorithms, Statistics, History... */
    @ElementCollection(fetch = FetchType.EAGER)
    @Builder.Default
    private Set<String> interests = new HashSet<>();

    /** Free text preferences, e.g. "I prefer short books". */
    @Column(length = 1000)
    private String preferences;

    /** Avatar picture (multimedia). */
    private String avatarUrl;

    private LocalDateTime createdAt;
}
