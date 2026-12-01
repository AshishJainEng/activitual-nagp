
package com.activityual.tracking.event;

import com.activityual.tracking.entity.TrackingLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class EventBridgePublisher {

    private static final Logger log = LoggerFactory.getLogger(EventBridgePublisher.class);

    @Value("${eventbridge.bus-name}")
    private String eventBusName;

    @Value("${analytics.event-endpoint}")
    private String analyticsEventEndpoint;

    private final RestTemplate restTemplate;

    public EventBridgePublisher(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public void publishActivityCompleted(TrackingLog latestLog, List<TrackingLog> userHistory) {

        List<Map<String, Object>> serializedHistory = userHistory.stream()
                .map(entry -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", entry.getId());
                    item.put("habitId", entry.getHabitId());
                    item.put("habitTitle", entry.getHabitTitle() != null
                            ? entry.getHabitTitle()
                            : "Habit #" + entry.getHabitId());
                    item.put("status", entry.getStatus());
                    item.put("loggedAt", entry.getLoggedAt().toString());
                    return item;
                })
                .toList();

        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("userId", latestLog.getUserId());
        detail.put("habitId", latestLog.getHabitId());
        detail.put("status", latestLog.getStatus());
        detail.put("loggedAt", latestLog.getLoggedAt().toString());
        detail.put("history", serializedHistory);

        Map<String, Object> eventBridgeEnvelope = new LinkedHashMap<>();
        eventBridgeEnvelope.put("version", "0");
        eventBridgeEnvelope.put("source", "com.activityual.tracking");
        eventBridgeEnvelope.put("detail-type", "ActivityCompleted");
        eventBridgeEnvelope.put("eventBusName", eventBusName);
        eventBridgeEnvelope.put("time", Instant.now().toString());
        eventBridgeEnvelope.put("detail", detail);

        try {
            restTemplate.postForEntity(
                    analyticsEventEndpoint,
                    eventBridgeEnvelope,
                    Map.class
            );

            log.info("Published ActivityCompleted event to EventBridge bus [{}] for user [{}]",
                    eventBusName, latestLog.getUserId());

        } catch (Exception ex) {
            log.warn("EventBridge target unreachable ({}): {}",
                    analyticsEventEndpoint, ex.getMessage());
        }
    }
}
