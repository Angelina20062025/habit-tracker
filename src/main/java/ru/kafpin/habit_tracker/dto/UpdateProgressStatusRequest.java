package ru.kafpin.habit_tracker.dto;

import lombok.Data;

@Data
public class UpdateProgressStatusRequest {
    private String status;
}