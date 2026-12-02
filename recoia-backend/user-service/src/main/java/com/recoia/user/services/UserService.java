package com.recoia.user.services;

import com.recoia.user.dtos.UserDtos.*;
import com.recoia.user.entities.Role;
import com.recoia.user.entities.User;
import com.recoia.user.repositories.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Business logic of the users (the controllers stay small and only call this class). */
@Service
@Transactional
public class UserService {

    /** Subjects a student can choose at registration (same words as the book genres of the university library). */
    public static final List<String> AVAILABLE_INTERESTS = List.of(
            "Algorithms", "Software engineering", "Databases", "Networks & security", "Computer systems",
            "Artificial intelligence", "Data science", "Mathematics", "Statistics", "Physics",
            "Chemistry", "Biology", "Economics", "Finance", "Marketing", "Management",
            "Psychology", "Sociology", "History", "Philosophy", "Literature",
            "Research methods", "Study skills");

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserService(UserRepository userRepository, JwtService jwtService) {
        this.userRepository = userRepository;
        this.jwtService = jwtService;
    }

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This email is already used");
        }
        User user = User.builder()
                .fullName(request.fullName())
                .email(request.email().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.password()))
                .role(Role.STUDENT) // nobody can register as admin
                .program(request.program())
                .interests(request.interests() == null ? new HashSet<>() : new HashSet<>(request.interests()))
                .preferences(request.preferences())
                .avatarUrl(defaultAvatar(request.email()))
                .createdAt(LocalDateTime.now())
                .build();
        user = userRepository.save(user);
        return new AuthResponse(jwtService.generateToken(user), toResponse(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email().toLowerCase())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong email or password");
        }
        return new AuthResponse(jwtService.generateToken(user), toResponse(user));
    }

    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        return toResponse(findUser(id));
    }

    public UserResponse updateProfile(Long id, ProfileUpdateRequest request) {
        User user = findUser(id);
        if (request.fullName() != null) user.setFullName(request.fullName());
        if (request.program() != null) user.setProgram(request.program());
        if (request.interests() != null) user.setInterests(new HashSet<>(request.interests()));
        if (request.preferences() != null) user.setPreferences(request.preferences());
        if (request.avatarUrl() != null) user.setAvatarUrl(request.avatarUrl());
        return toResponse(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listStudents() {
        return userRepository.findByRole(Role.STUDENT).stream().map(this::toResponse).toList();
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User " + id + " not found"));
    }

    /** Entity -> DTO (we never expose passwordHash). */
    private UserResponse toResponse(User u) {
        return new UserResponse(u.getId(), u.getFullName(), u.getEmail(), u.getRole().name(),
                u.getProgram(), new ArrayList<>(u.getInterests()), u.getPreferences(), u.getAvatarUrl());
    }

    /** A generated avatar picture, so every user has an image. */
    public static String defaultAvatar(String seed) {
        return "https://api.dicebear.com/9.x/thumbs/svg?seed=" + seed.replaceAll("[^a-zA-Z0-9]", "");
    }

    public BCryptPasswordEncoder getPasswordEncoder() {
        return passwordEncoder;
    }
}
