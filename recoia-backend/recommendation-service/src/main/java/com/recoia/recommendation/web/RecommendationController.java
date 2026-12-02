package com.recoia.recommendation.web;

import com.recoia.recommendation.dtos.RecommendationDtos.*;
import com.recoia.recommendation.services.RecommendationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;
    private final int defaultLimit;

    public RecommendationController(RecommendationService recommendationService,
                                    @Value("${recoia.recommendation.default-limit}") int defaultLimit) {
        this.recommendationService = recommendationService;
        this.defaultLimit = defaultLimit;
    }

    // GET /api/recommendations/me?limit=10  -> my personalised list
    @GetMapping("/me")
    public List<RecommendationResponse> mine(@RequestHeader("X-User-Id") Long studentId,
                                             @RequestParam(name = "limit", required = false) Integer limit) {
        int n = (limit == null || limit < 1) ? defaultLimit : Math.min(limit, 30);
        return recommendationService.recommend(studentId, n);
    }

    // GET /api/recommendations/stats  -> admin dashboard
    @GetMapping("/stats")
    public RecommendationStats stats() {
        return recommendationService.stats();
    }

    // POST /api/recommendations/admin/sync  -> compute the AI vectors of the whole catalog now
    @PostMapping("/admin/sync")
    public SyncResult sync() {
        return recommendationService.syncCatalog();
    }
}
