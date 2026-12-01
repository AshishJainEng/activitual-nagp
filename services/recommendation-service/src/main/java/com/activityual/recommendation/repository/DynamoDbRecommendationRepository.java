package com.activityual.recommendation.repository;

import com.activityual.recommendation.model.Recommendation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class DynamoDbRecommendationRepository {

    private static final Logger log = LoggerFactory.getLogger(DynamoDbRecommendationRepository.class);

    @Value("${aws.dynamodb.recommendations-table}")
    private String tableName;

    // Key-value store partitioned by userId (models Amazon DynamoDB ActivityRecommendations table)
    private final Map<String, Recommendation> itemsByUserId = new ConcurrentHashMap<>();

    public Recommendation putItem(Recommendation recommendation) {
        itemsByUserId.put(recommendation.getUserId(), recommendation);
        log.info("DynamoDB PutItem -> Table [{}], PartitionKey userId=[{}], Window=[{}]",
                tableName, recommendation.getUserId(), recommendation.getRecommendedTimeWindow());
        return recommendation;
    }

    public Optional<Recommendation> getItem(String userId) {
        return Optional.ofNullable(itemsByUserId.get(userId));
    }
}