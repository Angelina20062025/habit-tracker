package ru.kafpin.habit_tracker;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "habit_progress")
@Getter
@Setter
public class HabitProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "habit_id", nullable = false)
    private Habit habit;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate = LocalDate.now();

    @Column(name = "completed_date")
    private LocalDate completedDate;

    @Column(nullable = false)
    private String status = "ACTIVE";

    @Column(name = "current_count_streak")
    private Integer currentCountStreak = 0;

    @Column(name = "max_count_streak")
    private Integer maxCountStreak = 0;

    @Column(name = "current_period_streak")
    private Integer currentPeriodStreak = 0;

    @Column(name = "max_period_streak")
    private Integer maxPeriodStreak = 0;

    @Column(name = "missed_count")
    private Integer missedCount = 0;

    @Column(name = "reminder_enabled")
    private Boolean reminderEnabled = false;

    @Column(name = "reminder_time")
    private LocalTime reminderTime;

    @Column(columnDefinition = "smallint[]")
    private Short[] reminderDays;

    @Column(name = "last_reminder_sent_date")
    private LocalDate lastReminderSentDate;

    @Column(name = "last_counted_date")
    private LocalDate lastCountedDate;
}