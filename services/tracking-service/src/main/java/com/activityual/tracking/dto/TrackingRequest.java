package com.activityual.tracking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public class TrackingRequest {

    private String userId;

    @NotNull(message = "habitId is required")
    private Long habitId;

    private String habitTitle;

    @NotBlank(message = "status is required (DONE, MISSED, or COMPLETED)")
    private String status;

    private String notes;

    private LocalDateTime loggedAt;

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public Long getHabitId() { return habitId; }
    public void setHabitId(Long habitId) { this.habitId = habitId; }

    public String getHabitTitle() { return habitTitle; }
    public void setHabitTitle(String habitTitle) { this.habitTitle = habitTitle; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDateTime getLoggedAt() { return loggedAt; }
    public void setLoggedAt(LocalDateTime loggedAt) { this.loggedAt = loggedAt; }
}