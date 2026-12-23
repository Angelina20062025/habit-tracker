package ru.kafpin.habit_tracker;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.kafpin.habit_tracker.repository.HabitCompletionRepository;
import ru.kafpin.habit_tracker.repository.HabitProgressRepository;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProgressServiceTest {

    @Mock
    private HabitProgressRepository progressRepository;

    @Mock
    private HabitCompletionRepository completionRepository;

    @InjectMocks
    private ProgressService progressService;

    private HabitProgress buildProgress(int targetCount, String frequency) {
        Habit habit = new Habit();
        habit.setTargetCount(targetCount);
        habit.setFrequency(frequency);

        HabitProgress progress = new HabitProgress();
        progress.setHabit(habit);
        progress.setStatus("ACTIVE");
        progress.setCurrentCountStreak(0);
        progress.setMaxCountStreak(0);
        progress.setCurrentPeriodStreak(0);
        progress.setMaxPeriodStreak(0);
        progress.setMissedCount(0);
        return progress;
    }

    @Test
    void recalculateStats_shouldIncreaseCountStreak_andPeriod_whenGoalReached() {
        HabitProgress progress = buildProgress(1, "DAILY");
        LocalDate today = LocalDate.now();

        when(completionRepository.countByProgressAndCompletionDateAndStatus(progress, today, "DONE"))
                .thenReturn(1L);

        progressService.recalculateStats(progress);

        assertEquals(1, progress.getCurrentCountStreak());
        assertEquals(1, progress.getMaxCountStreak());
        assertEquals(1, progress.getCurrentPeriodStreak());
        assertEquals(1, progress.getMaxPeriodStreak());
        assertEquals(today, progress.getLastCountedDate());
        verify(progressRepository).save(progress);
    }

    @Test
    void recalculateStats_shouldNotIncreasePeriod_whenGoalNotReached() {
        HabitProgress progress = buildProgress(3, "DAILY");
        LocalDate today = LocalDate.now();

        when(completionRepository.countByProgressAndCompletionDateAndStatus(progress, today, "DONE"))
                .thenReturn(1L);

        progressService.recalculateStats(progress);

        assertEquals(1, progress.getCurrentCountStreak());
        assertEquals(0, progress.getCurrentPeriodStreak());
        assertNull(progress.getLastCountedDate());
        verify(progressRepository).save(progress);
    }

    @Test
    void recalculatePeriodStatsForAll_shouldResetMissed_whenYesterdayGoalReached() {
        HabitProgress progress = buildProgress(1, "DAILY");
        progress.setMissedCount(3);

        LocalDate yesterday = LocalDate.now().minusDays(1);

        when(progressRepository.findByStatus("ACTIVE")).thenReturn(List.of(progress));
        when(completionRepository.countByProgressAndCompletionDateAndStatus(progress, yesterday, "DONE"))
                .thenReturn(1L);

        progressService.recalculatePeriodStatsForAll();

        assertEquals(0, progress.getMissedCount());
        verify(progressRepository).save(progress);
    }

    @Test
    void recalculatePeriodStatsForAll_shouldIncreaseMissed_andResetStreaks_whenYesterdayGoalMissed() {
        HabitProgress progress = buildProgress(3, "DAILY");
        progress.setMissedCount(2);
        progress.setCurrentPeriodStreak(5);
        progress.setCurrentCountStreak(5);

        LocalDate yesterday = LocalDate.now().minusDays(1);

        when(progressRepository.findByStatus("ACTIVE")).thenReturn(List.of(progress));
        when(completionRepository.countByProgressAndCompletionDateAndStatus(progress, yesterday, "DONE"))
                .thenReturn(1L);

        progressService.recalculatePeriodStatsForAll();

        assertEquals(3, progress.getMissedCount());
        assertEquals(0, progress.getCurrentPeriodStreak());
        assertEquals(0, progress.getCurrentCountStreak());
        verify(progressRepository).save(progress);
    }
}