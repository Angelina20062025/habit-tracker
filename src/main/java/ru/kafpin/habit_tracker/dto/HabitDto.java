package ru.kafpin.habit_tracker.dto;

import lombok.Data;

@Data
public class HabitDto {
    private Long id;
    private String name;
    private String description;
    private Long categoryId;
    private String categoryName;
    private Integer targetCount;
    private String frequency;
    private Short[] weekdays;
    private boolean isTemplate;
}