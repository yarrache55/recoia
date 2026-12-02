package com.recoia.user.web;

import com.recoia.user.dtos.UserDtos.*;
import com.recoia.user.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Public endpoints (no token needed, see AuthFilter in the gateway). */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    // POST http://localhost:8080/api/auth/register
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return userService.register(request);
    }

    // POST http://localhost:8080/api/auth/login
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return userService.login(request);
    }

    // GET http://localhost:8080/api/auth/interests  -> choices shown in the registration form
    @GetMapping("/interests")
    public List<String> interests() {
        return UserService.AVAILABLE_INTERESTS;
    }
}
