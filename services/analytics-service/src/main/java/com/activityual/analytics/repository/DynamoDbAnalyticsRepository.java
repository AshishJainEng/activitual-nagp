package com.activityual.analytics.repository;

import com.activityual.analytics.model.AnalyticsSummary;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class DynamoDbAnalyticsRepository {

    private static final Logger log = LoggerFactory.getLogger(DynamoDbAnalyticsRepository.class);

    @Value("${aws.dynamodb.analytics-table}")
    private String tableName;

    // Key-value store partitioned by userId (models Amazon DynamoDB ActivityAnalytics table)
    private final Map<String, AnalyticsSummary> itemsByUserId = new ConcurrentHashMap<>();

    public AnalyticsSummary putItem(AnalyticsSummary summary) {
        itemsByUserId.put(summary.getUserId(), summary);
        log.info("DynamoDB PutItem -> Table [{}], PartitionKey userId=[{}], Streak={}, Consistency={}%",
                tableName, summary.getUserId(), summary.getCurrentStreak(), summary.getConsistencyRate());
        return summary;
    }

    public Optional<AnalyticsSummary> getItem(String userId) {
        return Optional.ofNullable(itemsByUserId.get(userId));
    }
}