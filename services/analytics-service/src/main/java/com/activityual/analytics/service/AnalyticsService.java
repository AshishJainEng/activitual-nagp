package com.activityual.analytics.service;

import com.activityual.analytics.lambda.AnalyticsLambdaHandler;
import com.activityual.analytics.model.AnalyticsSummary;
import com.activityual.analytics.repository.DynamoDbAnalyticsRepository;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class AnalyticsService {

    private final AnalyticsLambdaHandler lambdaHandler;
    private final DynamoDbAnalyticsRepository dynamoDbRepository;

    public AnalyticsService(AnalyticsLambdaHandler lambdaHandler, DynamoDbAnalyticsRepository dynamoDbRepository) {
        this.lambdaHandler = lambdaHandler;
        this.dynamoDbRepository = dynamoDbRepository;
    }

    public AnalyticsSummary processActivityEvent(Map<String, Object> eventPayload) {
        return lambdaHandler.handleRequest(eventPayload);
    }

    public AnalyticsSummary getAnalyticsForUser(String userId) {
        return dynamoDbRepository.getItem(userId)
                .orElseGet(() -> AnalyticsSummary.emptyForUser(userId));
    }
}
