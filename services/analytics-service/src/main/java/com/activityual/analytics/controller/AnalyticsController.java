package com.activityual.analytics.controller;

import com.activityual.analytics.model.AnalyticsSummary;
import com.activityual.analytics.service.AnalyticsService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    // EventBridge -> Lambda trigger endpoint
    @PostMapping("/api/events/activity-completed")
    public ResponseEntity<AnalyticsSummary> handleActivityCompletedEvent(
            @RequestBody Map<String, Object> eventPayload) {
        return ResponseEntity.ok(analyticsService.processActivityEvent(eventPayload));
    }

    // Read precomputed analytics from DynamoDB (via JWT or ?userId=...)
    @GetMapping("/api/analytics")
    public ResponseEntity<AnalyticsSummary> getAnalytics(
            @RequestParam(required = false) String userId,
            HttpServletRequest httpRequest) {
        String resolvedUserId = resolveUserId(httpRequest, userId);
        return ResponseEntity.ok(analyticsService.getAnalyticsForUser(resolvedUserId));
    }

    // Direct lookup by path variable
    @GetMapping("/api/analytics/{userId}")
    public ResponseEntity<AnalyticsSummary> getAnalyticsByUserId(@PathVariable String userId) {
        return ResponseEntity.ok(analyticsService.getAnalyticsForUser(userId));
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