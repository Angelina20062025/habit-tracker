package ru.kafpin.habit_tracker;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import ru.kafpin.habit_tracker.dto.ProgressDto;
import ru.kafpin.habit_tracker.dto.StartHabitRequest;
import ru.kafpin.habit_tracker.repository.HabitProgressRepository;
import ru.kafpin.habit_tracker.repository.HabitRepository;
import ru.kafpin.habit_tracker.repository.UserRepository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/progress")
public class ProgressController {

    private final HabitProgressRepository progressRepository;
    private final HabitRepository habitRepository;
    private final UserRepository userRepository;

    public ProgressController(HabitProgressRepository progressRepository, HabitRepository habitRepository, UserRepository userRepository) {
        this.progressRepository = progressRepository;
        this.habitRepository = habitRepository;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<List<ProgressDto>> getMyProgress() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElseThrow();

        List<ProgressDto> progressList = progressRepository.findByUser(currentUser).stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());

        return ResponseEntity.ok(progressList);
    }

    @PostMapping("/start")
    public ResponseEntity<?> startHabit(@RequestBody StartHabitRequest request) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElseThrow();
        
        Habit habit = habitRepository.findById(request.getHabitId())
                .orElseThrow(() -> new RuntimeException("Привычка не найдена"));

        Optional<HabitProgress> activeProgress = progressRepository.findByUserAndHabitAndStatus(currentUser, habit, "ACTIVE");
        if (activeProgress.isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body("У вас уже есть активный этап для этой привычки");
        }

        HabitProgress progress = new HabitProgress();
        progress.setUser(currentUser);
        progress.setHabit(habit);
        progressRepository.save(progress);

        return ResponseEntity.status(HttpStatus.CREATED).body(mapToDto(progress));
    }

    private ProgressDto mapToDto(HabitProgress progress) {
        ProgressDto dto = new ProgressDto();
        dto.setId(progress.getId());
        dto.setHabitId(progress.getHabit().getId());
        dto.setHabitName(progress.getHabit().getName());
        dto.setStatus(progress.getStatus());
        dto.setStartDate(progress.getStartDate());
        dto.setCompletedDate(progress.getCompletedDate());
        dto.setCurrentCountStreak(progress.getCurrentCountStreak());
        dto.setMaxCountStreak(progress.getMaxCountStreak());
        dto.setCurrentPeriodStreak(progress.getCurrentPeriodStreak());
        dto.setMaxPeriodStreak(progress.getMaxPeriodStreak());
        dto.setMissedCount(progress.getMissedCount());
        dto.setReminderEnabled(progress.getReminderEnabled());
        dto.setReminderTime(progress.getReminderTime());
        dto.setReminderDays(progress.getReminderDays());
        return dto;
    }
}