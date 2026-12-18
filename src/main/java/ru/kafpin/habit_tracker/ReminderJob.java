package ru.kafpin.habit_tracker;

import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.kafpin.habit_tracker.repository.HabitProgressRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

@Component
@EnableScheduling
public class ReminderJob {

    private final HabitProgressRepository progressRepository;

    public ReminderJob(HabitProgressRepository progressRepository) {
        this.progressRepository = progressRepository;
    }

    @Scheduled(cron = "0 * * * * *")
    @Transactional
    public void sendReminders() {
        LocalTime now = LocalTime.now();
        LocalDate today = LocalDate.now();

        List<HabitProgress> activeProgresses = progressRepository.findByStatus("ACTIVE");

        for (HabitProgress progress : activeProgresses) {
            if (Boolean.TRUE.equals(progress.getReminderEnabled()) && progress.getReminderTime() != null) {
                LocalTime reminderTime = progress.getReminderTime();
                
                if (now.getHour() == reminderTime.getHour() && now.getMinute() == reminderTime.getMinute()) {
                    if (progress.getLastReminderSentDate() == null || !progress.getLastReminderSentDate().equals(today)) {
                        System.out.println("Напоминание: " + progress.getUser().getEmail() + ", выполните привычку " + progress.getHabit().getName());
                        progress.setLastReminderSentDate(today);
                        progressRepository.save(progress);
                    }
                }
            }
        }
    }
}