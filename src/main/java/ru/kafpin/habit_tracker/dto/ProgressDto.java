package ru.kafpin.habit_tracker.dto;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class ProgressDto {
    private Long id;
    private Long habitId;
    private String habitName;
    private String status;
    private LocalDate startDate;
    private LocalDate completedDate;
    private Integer currentCountStreak;
    private Integer maxCountStreak;
    private Integer currentPeriodStreak;
    private Integer maxPeriodStreak;
    private Integer missedCount;
    private Boolean reminderEnabled;
    private LocalTime reminderTime;
    private Short[] reminderDays;
    private String frequency;
    private Long categoryId;
    private String categoryName;
    private Integer targetCount;
    private Long currentPeriodCount;
}