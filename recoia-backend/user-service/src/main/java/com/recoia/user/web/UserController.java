package com.recoia.user.web;

import com.recoia.user.dtos.UserDtos.*;
import com.recoia.user.services.UserService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * The header X-User-Id is added by the gateway after checking the token,
 * so here we simply read "who is calling".
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // GET /api/users/me  -> my profile
    @GetMapping("/me")
    public UserResponse me(@RequestHeader("X-User-Id") Long userId) {
        return userService.getById(userId);
    }

    // PUT /api/users/me  -> update my interests / program / preferences
    @PutMapping("/me")
    public UserResponse updateMe(@RequestHeader("X-User-Id") Long userId,
                                 @RequestBody ProfileUpdateRequest request) {
        return userService.updateProfile(userId, request);
    }

    // GET /api/users/{id}/profile  -> used by recommendation-service (OpenFeign)
    @GetMapping("/{id}/profile")
    public UserResponse profile(@PathVariable("id") Long id) {
        return userService.getById(id);
    }

    // GET /api/users  -> admin only (checked by the gateway)
    @GetMapping
    public List<UserResponse> students() {
        return userService.listStudents();
    }
}
