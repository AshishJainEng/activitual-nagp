package com.activityual.activity.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class HabitRequest {

    private String userId;

    @NotBlank(message = "Habit title is required")
    @Size(max = 150, message = "Title must not exceed 150 characters")
    private String title;

    @NotBlank(message = "Frequency is required (e.g., DAILY, WEEKLY)")
    private String frequency;

    @NotBlank(message = "Category is required (e.g., LEARNING, FITNESS, MINDFULNESS)")
    private String category;

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    private String notes;

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}