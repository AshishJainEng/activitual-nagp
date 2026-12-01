package com.activityual.tracking.controller;

import com.activityual.tracking.dto.TrackingRequest;
import com.activityual.tracking.dto.TrackingResponse;
import com.activityual.tracking.service.TrackingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tracking")
public class TrackingController {

    private final TrackingService trackingService;

    public TrackingController(TrackingService trackingService) {
        this.trackingService = trackingService;
    }

    @PostMapping
    public ResponseEntity<TrackingResponse> logStatus(
            @Valid @RequestBody TrackingRequest request,
            HttpServletRequest httpRequest) {
        String userId = resolveUserId(httpRequest, request.getUserId());
        TrackingResponse created = trackingService.recordActivity(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<TrackingResponse>> getUserLogs(
            @RequestParam(required = false) String userId,
            HttpServletRequest httpRequest) {
        String resolvedUserId = resolveUserId(httpRequest, userId);
        return ResponseEntity.ok(trackingService.getLogsByUser(resolvedUserId));
    }

    @GetMapping("/habit/{habitId}")
    public ResponseEntity<List<TrackingResponse>> getHabitLogs(
            @PathVariable Long habitId,
            @RequestParam(required = false) String userId,
            HttpServletRequest httpRequest) {
        String resolvedUserId = resolveUserId(httpRequest, userId);
        return ResponseEntity.ok(trackingService.getLogsByUserAndHabit(resolvedUserId, habitId));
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