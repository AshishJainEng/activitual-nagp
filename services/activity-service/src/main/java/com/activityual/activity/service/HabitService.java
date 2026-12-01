package com.activityual.activity.service;

import com.activityual.activity.dto.HabitRequest;
import com.activityual.activity.dto.HabitResponse;
import com.activityual.activity.entity.Habit;
import com.activityual.activity.repository.HabitRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class HabitService {

    private final HabitRepository habitRepository;

    public HabitService(HabitRepository habitRepository) {
        this.habitRepository = habitRepository;
    }

    @Transactional
    public HabitResponse createHabit(String userId, HabitRequest request) {
        Habit habit = new Habit();
        habit.setUserId(userId);
        habit.setTitle(request.getTitle().trim());
        habit.setFrequency(request.getFrequency().trim().toUpperCase());
        habit.setCategory(request.getCategory().trim().toUpperCase());
        habit.setNotes(request.getNotes());

        Habit saved = habitRepository.save(habit);
        return HabitResponse.fromEntity(saved);
    }

    @Transactional(readOnly = true)
    public List<HabitResponse> getUserHabits(String userId, String category) {
        List<Habit> habits = (category != null && !category.isBlank())
                ? habitRepository.findByUserIdAndCategoryIgnoreCaseOrderByCreatedAtDesc(userId, category.trim())
                : habitRepository.findByUserIdOrderByCreatedAtDesc(userId);

        return habits.stream().map(HabitResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public HabitResponse getHabitById(Long id, String userId) {
        Habit habit = habitRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NoSuchElementException("Habit not found with id: " + id));
        return HabitResponse.fromEntity(habit);
    }

    @Transactional
    public HabitResponse updateHabit(Long id, String userId, HabitRequest request) {
        Habit existing = habitRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NoSuchElementException("Habit not found with id: " + id));

        existing.setTitle(request.getTitle().trim());
        existing.setFrequency(request.getFrequency().trim().toUpperCase());
        existing.setCategory(request.getCategory().trim().toUpperCase());
        existing.setNotes(request.getNotes());

        Habit updated = habitRepository.save(existing);
        return HabitResponse.fromEntity(updated);
    }

    @Transactional
    public void deleteHabit(Long id, String userId) {
        Habit existing = habitRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NoSuchElementException("Habit not found with id: " + id));
        habitRepository.delete(existing);
    }
}