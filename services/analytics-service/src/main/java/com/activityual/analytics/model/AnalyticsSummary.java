package com.activityual.analytics.model;

import java.time.Instant;

public class AnalyticsSummary {

    private String userId;
    private int currentStreak;
    private int longestStreak;
    private double consistencyRate;
    private long totalLogs;
    private long completedCount;
    private long missedCount;
    private double missedRate;
    private String mostMissedHabit;
    private String updatedAt;

    public static AnalyticsSummary emptyForUser(String userId) {
        AnalyticsSummary summary = new AnalyticsSummary();
        summary.userId = userId;
        summary.currentStreak = 0;
        summary.longestStreak = 0;
        summary.consistencyRate = 0.0;
        summary.totalLogs = 0;
        summary.completedCount = 0;
        summary.missedCount = 0;
        summary.missedRate = 0.0;
        summary.mostMissedHabit = "None";
        summary.updatedAt = Instant.now().toString();
        return summary;
    }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public int getCurrentStreak() { return currentStreak; }
    public void setCurrentStreak(int currentStreak) { this.currentStreak = currentStreak; }

    public int getLongestStreak() { return longestStreak; }
    public void setLongestStreak(int longestStreak) { this.longestStreak = longestStreak; }

    public double getConsistencyRate() { return consistencyRate; }
    public void setConsistencyRate(double consistencyRate) { this.consistencyRate = consistencyRate; }

    public long getTotalLogs() { return totalLogs; }
    public void setTotalLogs(long totalLogs) { this.totalLogs = totalLogs; }

    public long getCompletedCount() { return completedCount; }
    public void setCompletedCount(long completedCount) { this.completedCount = completedCount; }

    public long getMissedCount() { return missedCount; }
    public void setMissedCount(long missedCount) { this.missedCount = missedCount; }

    public double getMissedRate() { return missedRate; }
    public void setMissedRate(double missedRate) { this.missedRate = missedRate; }

    public String getMostMissedHabit() { return mostMissedHabit; }
    public void setMostMissedHabit(String mostMissedHabit) { this.mostMissedHabit = mostMissedHabit; }

    public String getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(String updatedAt) { this.updatedAt = updatedAt; }
}