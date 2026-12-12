package ru.kafpin.habit_tracker.dto;

import lombok.Data;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Data
public class ProgressStatsDto {
    private Long progressId;
    private String habitName;
    private String frequency;
    private Integer targetCount;
    private Integer currentCountStreak;
    private Integer maxCountStreak;
    private Integer currentPeriodStreak;
    private Integer maxPeriodStreak;
    private Integer missedCount;
    private Integer totalCompletions;
    
    private List<DailyStat> dailyStats;
    
    @Data
    public static class DailyStat {
        private LocalDate date;
        private Long completedCount;
        private Boolean isGoalReached;
    }
}