package ru.kafpin.habit_tracker.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.kafpin.habit_tracker.Habit;
import ru.kafpin.habit_tracker.Role;
import ru.kafpin.habit_tracker.User;

import java.util.List;

public interface HabitRepository extends JpaRepository<Habit, Long> {

    @Query("SELECT h FROM Habit h WHERE h.isDeleted = false AND (h.createdBy IS NULL OR h.createdBy.role = :adminRole OR h.createdBy = :user)")
    List<Habit> findAvailableForUser(@Param("user") User user, @Param("adminRole") Role adminRole);

    List<Habit> findByIsDeletedFalse();
}