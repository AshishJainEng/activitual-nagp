package com.activityual.tracking.service;

import com.activityual.tracking.dto.TrackingRequest;
import com.activityual.tracking.dto.TrackingResponse;
import com.activityual.tracking.entity.TrackingLog;
import com.activityual.tracking.event.EventBridgePublisher;
import com.activityual.tracking.repository.TrackingLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class TrackingService {

    private static final Set<String> ALLOWED_STATUSES = Set.of("DONE", "MISSED", "COMPLETED");

    private final TrackingLogRepository trackingLogRepository;
    private final EventBridgePublisher eventBridgePublisher;

    public TrackingService(TrackingLogRepository trackingLogRepository, EventBridgePublisher eventBridgePublisher) {
        this.trackingLogRepository = trackingLogRepository;
        this.eventBridgePublisher = eventBridgePublisher;
    }

    @Transactional
    public TrackingResponse recordActivity(String userId, TrackingRequest request) {
        String normalizedStatus = request.getStatus().trim().toUpperCase();
        if (!ALLOWED_STATUSES.contains(normalizedStatus)) {
            throw new IllegalArgumentException("Invalid status. Allowed values: DONE, MISSED, COMPLETED");
        }

        TrackingLog entity = new TrackingLog();
        entity.setUserId(userId);
        entity.setHabitId(request.getHabitId());
        entity.setHabitTitle(request.getHabitTitle());
        entity.setStatus(normalizedStatus);
        entity.setNotes(request.getNotes());
        entity.setLoggedAt(request.getLoggedAt() != null ? request.getLoggedAt() : LocalDateTime.now());

        TrackingLog saved = trackingLogRepository.save(entity);

        List<TrackingLog> fullHistory = trackingLogRepository.findByUserIdOrderByLoggedAtDesc(userId);
        eventBridgePublisher.publishActivityCompleted(saved, fullHistory);

        return TrackingResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<TrackingResponse> getLogsByUser(String userId) {
        return trackingLogRepository.findByUserIdOrderByLoggedAtDesc(userId)
                .stream()
                .map(TrackingResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TrackingResponse> getLogsByUserAndHabit(String userId, Long habitId) {
        return trackingLogRepository.findByUserIdAndHabitIdOrderByLoggedAtDesc(userId, habitId)
                .stream()
                .map(TrackingResponse::fromEntity)
                .toList();
    }
}