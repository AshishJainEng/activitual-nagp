
package com.activityual.analytics.lambda;

import com.activityual.analytics.model.AnalyticsSummary;
import com.activityual.analytics.model.RecommendationItem;
import com.activityual.analytics.repository.DynamoDbAnalyticsRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class AnalyticsLambdaHandler {

    private static final Logger log =
            LoggerFactory.getLogger(AnalyticsLambdaHandler.class);

    @Value("${recommendation.sync-endpoint}")
    private String recommendationSyncEndpoint;

    private final DynamoDbAnalyticsRepository dynamoDbRepository;
    private final RestTemplate restTemplate;

    public AnalyticsLambdaHandler(
            DynamoDbAnalyticsRepository dynamoDbRepository,
            RestTemplate restTemplate) {

        this.dynamoDbRepository = dynamoDbRepository;
        this.restTemplate = restTemplate;
    }

    /**
     * AWS Lambda entry point triggered by Amazon EventBridge
     * on ActivityCompleted events.
     *
     * Computes:
     * 1. Current streak
     * 2. Longest streak
     * 3. Consistency rate
     * 4. Missed activity statistics
     * 5. Personalized timing and frequency recommendations
     *
     * Persists analytics to DynamoDB.
     */
    @SuppressWarnings("unchecked")
    public AnalyticsSummary handleRequest(
            Map<String, Object> eventBridgeEvent) {

        Map<String, Object> detail =
                (Map<String, Object>) eventBridgeEvent.get("detail");

        if (detail == null || detail.get("userId") == null) {
            throw new IllegalArgumentException(
                    "Invalid EventBridge payload: missing 'detail.userId'");
        }

        String userId = detail.get("userId").toString();

        List<Map<String, Object>> history =
                (List<Map<String, Object>>) detail.getOrDefault(
                        "history", List.of());

        long totalLogs = history.size();

        long completedCount = history.stream()
                .filter(entry -> isCompletedStatus(
                        String.valueOf(entry.get("status"))))
                .count();

        long missedCount = history.stream()
                .filter(entry -> "MISSED".equalsIgnoreCase(
                        String.valueOf(entry.get("status"))))
                .count();

        // 1. Calculate Current and Longest Streak

        List<LocalDate> sortedCompletionDates = history.stream()
                .filter(entry -> isCompletedStatus(
                        String.valueOf(entry.get("status"))))
                .map(entry -> parseTimestamp(
                        String.valueOf(entry.get("loggedAt"))).toLocalDate())
                .distinct()
                .sorted()
                .toList();

        int currentStreak =
                calculateCurrentStreak(sortedCompletionDates);

        int longestStreak =
                calculateLongestStreak(sortedCompletionDates);

        // 2. Calculate Consistency Rate

        double consistencyRate = totalLogs == 0
                ? 0.0
                : Math.round(
                        (completedCount * 1000.0) / totalLogs) / 10.0;

        // 3. Calculate Missed Activity Statistics

        double missedRate = totalLogs == 0
                ? 0.0
                : Math.round(
                        (missedCount * 1000.0) / totalLogs) / 10.0;

        String mostMissedHabit = history.stream()
                .filter(entry -> "MISSED".equalsIgnoreCase(
                        String.valueOf(entry.get("status"))))
                .collect(Collectors.groupingBy(
                        entry -> String.valueOf(
                                entry.getOrDefault(
                                        "habitTitle", "General Habit")),
                        Collectors.counting()))
                .entrySet()
                .stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("None");

        // 4. Store AnalyticsSummary in DynamoDB

        AnalyticsSummary summary = new AnalyticsSummary();

        summary.setUserId(userId);
        summary.setCurrentStreak(currentStreak);
        summary.setLongestStreak(longestStreak);
        summary.setConsistencyRate(consistencyRate);
        summary.setTotalLogs(totalLogs);
        summary.setCompletedCount(completedCount);
        summary.setMissedCount(missedCount);
        summary.setMissedRate(missedRate);
        summary.setMostMissedHabit(mostMissedHabit);
        summary.setUpdatedAt(Instant.now().toString());

        dynamoDbRepository.putItem(summary);

        // 5. Calculate Personalized Recommendations

        RecommendationItem recommendation = buildRecommendation(
                userId,
                history,
                consistencyRate,
                mostMissedHabit
        );

        publishRecommendationToDynamoDb(recommendation);

        return summary;
    }

    /**
     * Builds personalized timing and frequency recommendations.
     */
    private RecommendationItem buildRecommendation(
            String userId,
            List<Map<String, Object>> history,
            double consistencyRate,
            String mostMissedHabit) {

        int peakHour = history.stream()
                .filter(entry -> isCompletedStatus(
                        String.valueOf(entry.get("status"))))
                .collect(Collectors.groupingBy(
                        entry -> parseTimestamp(
                                String.valueOf(entry.get("loggedAt")))
                                .getHour(),
                        Collectors.counting()))
                .entrySet()
                .stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(8);

        int endHour = (peakHour + 1) % 24;

        String window = String.format(
                "%02d:00 - %02d:00",
                peakHour,
                endHour
        );

        String timingSuggestion = String.format(
                "You complete most activities between %s. "
                        + "Schedule your highest-priority habit in this window.",
                window
        );

        String frequencySuggestion;

        if (consistencyRate < 50.0) {

            frequencySuggestion = "Your consistency rate is "
                    + consistencyRate
                    + "%. Temporarily reduce daily targets to "
                    + "3–4 sessions/week to rebuild momentum.";

        } else if (consistencyRate < 80.0) {

            frequencySuggestion = "Solid progress ("
                    + consistencyRate
                    + "% consistency). Anchor '"
                    + mostMissedHabit
                    + "' immediately after an existing routine.";

        } else {

            frequencySuggestion = "High consistency ("
                    + consistencyRate
                    + "%). Maintain your current cadence or "
                    + "gradually increase session duration by 10%.";
        }

        RecommendationItem item = new RecommendationItem();

        item.setUserId(userId);
        item.setPeakHour(peakHour);
        item.setRecommendedTimeWindow(window);
        item.setTimingSuggestion(timingSuggestion);
        item.setFrequencySuggestion(frequencySuggestion);
        item.setFocusHabit(mostMissedHabit);

        return item;
    }

    /**
     * Syncs recommendations with the recommendation service.
     */
    private void publishRecommendationToDynamoDb(
            RecommendationItem recommendation) {

        try {

            restTemplate.postForEntity(
                    recommendationSyncEndpoint,
                    recommendation,
                    Map.class
            );

            log.info(
                    "Synced personalized recommendations to DynamoDB for user [{}]",
                    recommendation.getUserId()
            );

        } catch (Exception ex) {

            log.warn(
                    "Recommendation service sync warning ({}): {}",
                    recommendationSyncEndpoint,
                    ex.getMessage()
            );
        }
    }

    /**
     * Calculates the current consecutive-day streak.
     * Counts today or yesterday as the starting date.
     */
    private int calculateCurrentStreak(
            List<LocalDate> sortedDates) {

        if (sortedDates.isEmpty()) {
            return 0;
        }

        Set<LocalDate> dateSet = new HashSet<>(sortedDates);

        LocalDate cursor = LocalDate.now(ZoneOffset.UTC);

        if (!dateSet.contains(cursor)) {
            cursor = cursor.minusDays(1);
        }

        int streak = 0;

        while (dateSet.contains(cursor)) {
            streak++;
            cursor = cursor.minusDays(1);
        }

        return streak;
    }

    /**
     * Calculates the longest consecutive-day streak.
     */
    private int calculateLongestStreak(
            List<LocalDate> sortedDates) {

        if (sortedDates.isEmpty()) {
            return 0;
        }

        int maxStreak = 1;
        int current = 1;

        for (int i = 1; i < sortedDates.size(); i++) {

            if (sortedDates.get(i).equals(
                    sortedDates.get(i - 1).plusDays(1))) {

                current++;
                maxStreak = Math.max(maxStreak, current);

            } else {
                current = 1;
            }
        }

        return maxStreak;
    }

    /**
     * Checks whether an activity is completed.
     */
    private boolean isCompletedStatus(String status) {

        return "COMPLETED".equalsIgnoreCase(status)
                || "DONE".equalsIgnoreCase(status);
    }

    /**
     * Parses timestamps supporting both Instant and LocalDateTime formats.
     */
    private LocalDateTime parseTimestamp(String raw) {

        try {

            return Instant.parse(raw)
                    .atZone(ZoneOffset.UTC)
                    .toLocalDateTime();

        } catch (Exception ignored) {

            try {

                return LocalDateTime.parse(raw);

            } catch (Exception ex) {

                throw new IllegalArgumentException(
                        "Invalid loggedAt timestamp: " + raw,
                        ex
                );
            }
        }
    }
}
