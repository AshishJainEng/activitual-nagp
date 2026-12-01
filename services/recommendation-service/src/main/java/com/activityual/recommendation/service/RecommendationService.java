package com.activityual.recommendation.service;

import com.activityual.recommendation.model.Recommendation;
import com.activityual.recommendation.repository.DynamoDbRecommendationRepository;
import org.springframework.stereotype.Service;

@Service
public class RecommendationService {

    private final DynamoDbRecommendationRepository dynamoDbRepository;

    public RecommendationService(DynamoDbRecommendationRepository dynamoDbRepository) {
        this.dynamoDbRepository = dynamoDbRepository;
    }

    public Recommendation saveRecommendation(Recommendation recommendation) {
        if (recommendation.getUserId() == null || recommendation.getUserId().isBlank()) {
            throw new IllegalArgumentException("userId is required to persist recommendation");
        }
        return dynamoDbRepository.putItem(recommendation);
    }

    public Recommendation getRecommendationsForUser(String userId) {
        return dynamoDbRepository.getItem(userId)
                .orElseGet(() -> Recommendation.defaultForUser(userId));
    }
}