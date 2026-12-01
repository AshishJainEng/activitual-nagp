package com.activityual.activity.repository;

import com.activityual.activity.entity.Habit;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface HabitRepository extends JpaRepository<Habit, Long> {
    List<Habit> findByUserIdOrderByCreatedAtDesc(String userId);
    List<Habit> findByUserIdAndCategoryIgnoreCaseOrderByCreatedAtDesc(String userId, String category);
    Optional<Habit> findByIdAndUserId(Long id, String userId);
}