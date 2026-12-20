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
    private final EmailService emailService;

    public ReminderJob(HabitProgressRepository progressRepository, EmailService emailService) {
        this.progressRepository = progressRepository;
        this.emailService = emailService;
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
                        try {
                            emailService.sendReminder(
                                    progress.getUser().getEmail(),
                                    progress.getHabit().getName()
                            );
                            progress.setLastReminderSentDate(today);
                            progressRepository.save(progress);
                        } catch (Exception e) {
                            System.err.println("Не удалось отправить напоминание на "
                                    + progress.getUser().getEmail() + ": " + e.getMessage());
                        }
                    }
                }
            }
        }
    }
}