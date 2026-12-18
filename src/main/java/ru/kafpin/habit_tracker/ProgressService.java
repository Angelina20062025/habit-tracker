package ru.kafpin.habit_tracker;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.kafpin.habit_tracker.repository.HabitCompletionRepository;
import ru.kafpin.habit_tracker.repository.HabitProgressRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.List;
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
        int targetCount = progress.getHabit().getTargetCount();

        int currentCount = (progress.getCurrentCountStreak() == null) ? 0 : progress.getCurrentCountStreak();
        currentCount += 1;
        progress.setCurrentCountStreak(currentCount);

        if (progress.getMaxCountStreak() == null || currentCount > progress.getMaxCountStreak()) {
            progress.setMaxCountStreak(currentCount);
        }

        if (todayCount >= targetCount && (progress.getLastCountedDate() == null || !progress.getLastCountedDate().equals(today))) {
            int currentPeriod = (progress.getCurrentPeriodStreak() == null) ? 0 : progress.getCurrentPeriodStreak();
            currentPeriod += 1;
            progress.setCurrentPeriodStreak(currentPeriod);

            if (progress.getMaxPeriodStreak() == null || currentPeriod > progress.getMaxPeriodStreak()) {
                progress.setMaxPeriodStreak(currentPeriod);
            }
            progress.setLastCountedDate(today);
        }

        progressRepository.save(progress);
    }

    @Scheduled(cron = "0 5 0 * * *")
    @Transactional
    public void recalculatePeriodStatsForAll() {
        List<HabitProgress> activeProgresses = progressRepository.findByStatus("ACTIVE");
        LocalDate yesterday = LocalDate.now().minusDays(1);

        for (HabitProgress progress : activeProgresses) {
            long yesterdayCount = completionRepository.countByProgressAndCompletionDateAndStatus(progress, yesterday, "DONE");
            int targetCount = progress.getHabit().getTargetCount();

            if (yesterdayCount >= targetCount) {
                progress.setMissedCount(0);
            } else {
                progress.setMissedCount((progress.getMissedCount() == null ? 0 : progress.getMissedCount()) + 1);
                progress.setCurrentPeriodStreak(0);
                progress.setCurrentCountStreak(0);
            }
            progressRepository.save(progress);
        }
    }
}