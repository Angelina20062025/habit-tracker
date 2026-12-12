package ru.kafpin.habit_tracker.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.kafpin.habit_tracker.Habit;
import ru.kafpin.habit_tracker.HabitProgress;
import ru.kafpin.habit_tracker.User;

import java.util.List;
import java.util.Optional;

public interface HabitProgressRepository extends JpaRepository<HabitProgress, Long> {
    
    List<HabitProgress> findByUser(User user);
    
    Optional<HabitProgress> findByUserAndHabitAndStatus(User user, Habit habit, String status);
    
    List<HabitProgress> findByStatus(String status);
}