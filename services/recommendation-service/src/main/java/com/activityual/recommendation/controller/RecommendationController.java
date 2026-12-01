package com.activityual.recommendation.controller;

import com.activityual.recommendation.model.Recommendation;
import com.activityual.recommendation.service.RecommendationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    // Receives precomputed timing & frequency suggestions written by AWS Lambda
    @PostMapping("/sync")
    public ResponseEntity<Recommendation> syncFromLambda(@RequestBody Recommendation recommendation) {
        return ResponseEntity.ok(recommendationService.saveRecommendation(recommendation));
    }

    // Read personalized recommendations from DynamoDB (via JWT or ?userId=...)
    @GetMapping
    public ResponseEntity<Recommendation> getRecommendations(
            @RequestParam(required = false) String userId,
            HttpServletRequest httpRequest) {
        String resolvedUserId = resolveUserId(httpRequest, userId);
        return ResponseEntity.ok(recommendationService.getRecommendationsForUser(resolvedUserId));
    }

    // Direct lookup by path variable
    @GetMapping("/{userId}")
    public ResponseEntity<Recommendation> getRecommendationsByUserId(@PathVariable String userId) {
        return ResponseEntity.ok(recommendationService.getRecommendationsForUser(userId));
    }

    private String resolveUserId(HttpServletRequest request, String fallbackUserId) {
        Object authUser = request.getAttribute("authenticatedUser");
        if (authUser != null) {
            return authUser.toString();
        }
        if (fallbackUserId != null && !fallbackUserId.isBlank()) {
            return fallbackUserId.trim();
        }
        throw new IllegalArgumentException("userId is required via JWT Authorization header or userId parameter");
    }
}