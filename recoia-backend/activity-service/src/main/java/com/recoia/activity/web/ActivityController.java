package com.recoia.activity.web;

import com.recoia.activity.dtos.ActivityDtos.*;
import com.recoia.activity.services.ActivityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST API of the student activity.
 * X-User-Id = the logged-in student (added by the gateway).
 */
@RestController
@RequestMapping("/api/activity")
public class ActivityController {

    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    // POST /api/activity/views        {"bookId": 3}
    @PostMapping("/views")
    @ResponseStatus(HttpStatus.CREATED)
    public void view(@RequestHeader("X-User-Id") Long studentId, @Valid @RequestBody ViewRequest request) {
        activityService.addView(studentId, request.bookId());
    }

    // PUT /api/activity/ratings       {"bookId": 3, "stars": 4}
    @PutMapping("/ratings")
    public RatingResponse rate(@RequestHeader("X-User-Id") Long studentId, @Valid @RequestBody RatingRequest request) {
        return activityService.rate(studentId, request.bookId(), request.stars());
    }

    // GET /api/activity/ratings/me
    @GetMapping("/ratings/me")
    public List<RatingResponse> myRatings(@RequestHeader("X-User-Id") Long studentId) {
        return activityService.myRatings(studentId);
    }

    // POST /api/activity/favorites    {"bookId": 3}
    @PostMapping("/favorites")
    @ResponseStatus(HttpStatus.CREATED)
    public void addFavorite(@RequestHeader("X-User-Id") Long studentId, @Valid @RequestBody FavoriteRequest request) {
        activityService.addFavorite(studentId, request.bookId());
    }

    // DELETE /api/activity/favorites/3
    @DeleteMapping("/favorites/{bookId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeFavorite(@RequestHeader("X-User-Id") Long studentId, @PathVariable("bookId") Long bookId) {
        activityService.removeFavorite(studentId, bookId);
    }

    // GET /api/activity/favorites/me  -> list of book ids
    @GetMapping("/favorites/me")
    public List<Long> myFavorites(@RequestHeader("X-User-Id") Long studentId) {
        return activityService.myFavorites(studentId);
    }

    // POST /api/activity/feedback     {"bookId": 3, "accepted": false}
    @PostMapping("/feedback")
    @ResponseStatus(HttpStatus.CREATED)
    public void feedback(@RequestHeader("X-User-Id") Long studentId, @Valid @RequestBody FeedbackRequest request) {
        activityService.giveFeedback(studentId, request.bookId(), request.accepted());
    }

    // GET /api/activity/books/3       -> average rating, views, my rating, is it in my favorites
    @GetMapping("/books/{bookId}")
    public BookActivityResponse bookActivity(@RequestHeader("X-User-Id") Long studentId,
                                             @PathVariable("bookId") Long bookId) {
        return activityService.bookActivity(studentId, bookId);
    }

    // GET /api/activity/stats         -> admin dashboard (admin only, checked by the gateway)
    @GetMapping("/stats")
    public StatsResponse stats() {
        return activityService.stats();
    }
}
