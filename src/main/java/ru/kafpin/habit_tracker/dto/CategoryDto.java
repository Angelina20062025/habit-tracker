package ru.kafpin.habit_tracker.dto;

import lombok.Data;

@Data
public class CategoryDto {
    private Long id;
    private String name;
    private Boolean isSystem;
}