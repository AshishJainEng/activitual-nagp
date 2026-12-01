package com.activityual.analytics.model;

import java.time.Instant;

public class RecommendationItem {

    private String userId;
    private String recommendedTimeWindow;
    private int peakHour;
    private String timingSuggestion;
    private String frequencySuggestion;
    private String focusHabit;
    private String generatedAt;

    public RecommendationItem() {
        this.generatedAt = Instant.now().toString();
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getRecommendedTimeWindow() { return recommendedTimeWindow; }
    public void setRecommendedTimeWindow(String recommendedTimeWindow) { this.recommendedTimeWindow = recommendedTimeWindow; }

    public int getPeakHour() { return peakHour; }
    public void setPeakHour(int peakHour) { this.peakHour = peakHour; }

    public String getTimingSuggestion() { return timingSuggestion; }
    public void setTimingSuggestion(String timingSuggestion) { this.timingSuggestion = timingSuggestion; }

    public String getFrequencySuggestion() { return frequencySuggestion; }
    public void setFrequencySuggestion(String frequencySuggestion) { this.frequencySuggestion = frequencySuggestion; }

    public String getFocusHabit() { return focusHabit; }
    public void setFocusHabit(String focusHabit) { this.focusHabit = focusHabit; }

    public String getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(String generatedAt) { this.generatedAt = generatedAt; }
}