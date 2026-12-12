package ru.kafpin.habit_tracker;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.kafpin.habit_tracker.repository.HabitCompletionRepository;
import ru.kafpin.habit_tracker.repository.HabitProgressRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.Locale;

@Service
public class ProgressService {

    private final HabitProgressRepository progressRepository;
    private final HabitCompletionRepository completionRepository;

    public ProgressService(HabitProgressRepository progressRepository, HabitCompletionRepository completionRepository) {
        this.progressRepository = progressRepository;
        this.completionRepository = completionRepository;
    }

    @Transactional
    public void recalculateStats(HabitProgress progress) {
        LocalDate today = LocalDate.now();
        
        long todayCount = completionRepository.countByProgressAndCompletionDateAndStatus(progress, today, "DONE");
        long targetCount = progress.getHabit().getTargetCount();
        
        if (todayCount > 0) {
            if (progress.getCurrentCountStreak() == 0) {
                progress.setCurrentCountStreak(1);
            } else {
                progress.setCurrentCountStreak(progress.getCurrentCountStreak() + 1);
            }
            if (progress.getCurrentCountStreak() > progress.getMaxCountStreak()) {
                progress.setMaxCountStreak(progress.getCurrentCountStreak());
            }
        }

        if (todayCount >= targetCount) {
            progress.setCurrentPeriodStreak(progress.getCurrentPeriodStreak() + 1);
            if (progress.getCurrentPeriodStreak() > progress.getMaxPeriodStreak()) {
                progress.setMaxPeriodStreak(progress.getCurrentPeriodStreak());
            }
            progress.setMissedCount(0);
        } else {
            progress.setMissedCount(progress.getMissedCount() + 1);
        }

        progressRepository.save(progress);
    }
}