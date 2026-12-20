package ru.kafpin.habit_tracker.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.kafpin.habit_tracker.HabitCompletion;
import ru.kafpin.habit_tracker.HabitProgress;

import java.time.LocalDate;
import java.util.List;

public interface HabitCompletionRepository extends JpaRepository<HabitCompletion, Long> {
    
    List<HabitCompletion> findByProgressOrderByCompletionDateDesc(HabitProgress progress);
    
    long countByProgressAndCompletionDateAndStatus(HabitProgress progress, LocalDate completionDate, String status);
    long countByProgressAndStatus(HabitProgress progress, String status);
    long countByProgressAndCompletionDateBetweenAndStatus(HabitProgress progress, LocalDate start, LocalDate end, String status);

    @Query("SELECT hc FROM HabitCompletion hc WHERE hc.progress = :progress AND hc.completionDate >= :startDate ORDER BY hc.completionDate ASC")
    List<HabitCompletion> findCompletionsFromDate(@Param("progress") HabitProgress progress, @Param("startDate") LocalDate startDate);
}