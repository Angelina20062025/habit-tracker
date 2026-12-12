package ru.kafpin.habit_tracker.dto;

import lombok.Data;

@Data
public class CreateHabitRequest {
    private String name;
    private String description;
    private Long categoryId;
    private Integer targetCount;
    private String frequency;
    private Short[] weekdays;
}