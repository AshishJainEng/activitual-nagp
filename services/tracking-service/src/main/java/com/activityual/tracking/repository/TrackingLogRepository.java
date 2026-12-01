package com.activityual.tracking.repository;

import com.activityual.tracking.entity.TrackingLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TrackingLogRepository extends JpaRepository<TrackingLog, Long> {
    List<TrackingLog> findByUserIdOrderByLoggedAtDesc(String userId);
    List<TrackingLog> findByUserIdAndHabitIdOrderByLoggedAtDesc(String userId, Long habitId);
}