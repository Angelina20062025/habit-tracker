package ru.kafpin.habit_tracker.dto;

import lombok.Data;

@Data
public class CreateCompletionRequest {
    private Long progressId;
    private String note;
}