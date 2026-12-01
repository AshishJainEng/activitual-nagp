package com.activityual.activity.dto;

import com.activityual.activity.entity.Habit;
import java.time.LocalDateTime;

public class HabitResponse {

    private Long id;
    private String userId;
    private String title;
    private String frequency;
    private String category;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static HabitResponse fromEntity(Habit habit) {
        HabitResponse dto = new HabitResponse();
        dto.id = habit.getId();
        dto.userId = habit.getUserId();
        dto.title = habit.getTitle();
        dto.frequency = habit.getFrequency();
        dto.category = habit.getCategory();
        dto.notes = habit.getNotes();
        dto.createdAt = habit.getCreatedAt();
        dto.updatedAt = habit.getUpdatedAt();
        return dto;
    }

    public Long getId() { return id; }
    public String getUserId() { return userId; }
    public String getTitle() { return title; }
    public String getFrequency() { return frequency; }
    public String getCategory() { return category; }
    public String getNotes() { return notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}