package com.activityual.tracking.dto;

import com.activityual.tracking.entity.TrackingLog;
import java.time.LocalDateTime;

public class TrackingResponse {

    private Long id;
    private String userId;
    private Long habitId;
    private String habitTitle;
    private String status;
    private String notes;
    private LocalDateTime loggedAt;

    public static TrackingResponse fromEntity(TrackingLog log) {
        TrackingResponse dto = new TrackingResponse();
        dto.id = log.getId();
        dto.userId = log.getUserId();
        dto.habitId = log.getHabitId();
        dto.habitTitle = log.getHabitTitle();
        dto.status = log.getStatus();
        dto.notes = log.getNotes();
        dto.loggedAt = log.getLoggedAt();
        return dto;
    }

    public Long getId() { return id; }
    public String getUserId() { return userId; }
    public Long getHabitId() { return habitId; }
    public String getHabitTitle() { return habitTitle; }
    public String getStatus() { return status; }
    public String getNotes() { return notes; }
    public LocalDateTime getLoggedAt() { return loggedAt; }
}