package ru.kafpin.habit_tracker.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.kafpin.habit_tracker.Category;
import ru.kafpin.habit_tracker.User;

import java.util.List;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    @Query("SELECT c FROM Category c WHERE c.isDeleted = false AND (c.isSystem = true OR c.createdBy = :user)")
    List<Category> findAvailableForUser(@Param("user") User user);

    List<Category> findByIsDeletedFalse();

    boolean existsByNameAndIsSystemTrue(String name);
    boolean existsByNameAndCreatedBy(String name, User createdBy);
}