package ru.kafpin.habit_tracker.dto;

import lombok.Data;

@Data
public class OverallStatsDto {
    private long totalHabits;
    private long activeCount;
    private long completedCount;
    private long abandonedCount;
    private long totalCompletions;
    private int maxCountStreak;
    private String maxCountStreakHabitName;
    private int maxPeriodStreak;
    private String maxPeriodStreakHabitName;
}