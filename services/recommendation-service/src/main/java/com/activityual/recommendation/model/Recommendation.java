package com.activityual.recommendation.model;

import java.time.Instant;

public class Recommendation {

    private String userId;
    private String recommendedTimeWindow;
    private int peakHour;
    private String timingSuggestion;
    private String frequencySuggestion;
    private String focusHabit;
    private String generatedAt;

    public Recommendation() {
    }

    public static Recommendation defaultForUser(String userId) {
        Recommendation rec = new Recommendation();
        rec.userId = userId;
        rec.recommendedTimeWindow = "08:00 - 09:00";
        rec.peakHour = 8;
        rec.timingSuggestion = "Log your first activity to unlock personalized peak-hour scheduling insights.";
        rec.frequencySuggestion = "Start with 3–5 sessions per week to build a sustainable habit baseline.";
        rec.focusHabit = "None";
        rec.generatedAt = Instant.now().toString();
        return rec;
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