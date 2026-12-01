package com.activityual.activity.controller;

import com.activityual.activity.dto.HabitRequest;
import com.activityual.activity.dto.HabitResponse;
import com.activityual.activity.service.HabitService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/activities")
public class HabitController {

    private final HabitService habitService;

    public HabitController(HabitService habitService) {
        this.habitService = habitService;
    }

    @PostMapping
    public ResponseEntity<HabitResponse> createHabit(
            @Valid @RequestBody HabitRequest request,
            HttpServletRequest httpRequest) {
        String userId = resolveUserId(httpRequest, request.getUserId());
        HabitResponse created = habitService.createHabit(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<List<HabitResponse>> getAllHabits(
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String category,
            HttpServletRequest httpRequest) {
        String resolvedUserId = resolveUserId(httpRequest, userId);
        return ResponseEntity.ok(habitService.getUserHabits(resolvedUserId, category));
    }

    @GetMapping("/{id}")
    public ResponseEntity<HabitResponse> getHabitById(
            @PathVariable Long id,
            @RequestParam(required = false) String userId,
            HttpServletRequest httpRequest) {
        String resolvedUserId = resolveUserId(httpRequest, userId);
        return ResponseEntity.ok(habitService.getHabitById(id, resolvedUserId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<HabitResponse> updateHabit(
            @PathVariable Long id,
            @Valid @RequestBody HabitRequest request,
            HttpServletRequest httpRequest) {
        String resolvedUserId = resolveUserId(httpRequest, request.getUserId());
        return ResponseEntity.ok(habitService.updateHabit(id, resolvedUserId, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteHabit(
            @PathVariable Long id,
            @RequestParam(required = false) String userId,
            HttpServletRequest httpRequest) {
        String resolvedUserId = resolveUserId(httpRequest, userId);
        habitService.deleteHabit(id, resolvedUserId);
        return ResponseEntity.noContent().build();
    }

    // Prioritizes verified JWT subject; falls back to request param for standalone testing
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