package ru.kafpin.habit_tracker;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import ru.kafpin.habit_tracker.dto.ProgressDto;
import ru.kafpin.habit_tracker.dto.StartHabitRequest;
import ru.kafpin.habit_tracker.repository.HabitCompletionRepository;
import ru.kafpin.habit_tracker.repository.HabitProgressRepository;
import ru.kafpin.habit_tracker.repository.HabitRepository;
import ru.kafpin.habit_tracker.repository.UserRepository;
import ru.kafpin.habit_tracker.dto.UpdateProgressStatusRequest;
import ru.kafpin.habit_tracker.dto.ProgressStatsDto;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.util.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.core.io.InputStreamResource;
import java.io.IOException;
import java.io.ByteArrayInputStream;
import java.util.List;

@RestController
@RequestMapping("/api/progress")
public class ProgressController {

    private final HabitProgressRepository progressRepository;
    private final HabitRepository habitRepository;
    private final UserRepository userRepository;
    private final HabitCompletionRepository completionRepository;
    private final ExcelReportService excelReportService;

    public ProgressController(HabitProgressRepository progressRepository,
                              HabitRepository habitRepository,
                              UserRepository userRepository,
                              HabitCompletionRepository completionRepository,
                              ExcelReportService excelReportService) {
        this.progressRepository = progressRepository;
        this.habitRepository = habitRepository;
        this.userRepository = userRepository;
        this.completionRepository = completionRepository;
        this.excelReportService = excelReportService;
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

    @PatchMapping("/{id}/reminder")
    public ResponseEntity<?> updateReminder(@PathVariable Long id, @RequestBody java.util.Map<String, Object> request) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElseThrow();

        HabitProgress progress = progressRepository.findById(id).orElseThrow();
        if (!progress.getUser().getId().equals(currentUser.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        Boolean enabled = (Boolean) request.get("reminderEnabled");
        String timeStr = (String) request.get("reminderTime");

        progress.setReminderEnabled(enabled);
        if (timeStr != null && !timeStr.isEmpty()) {
            progress.setReminderTime(java.time.LocalTime.parse(timeStr));
        } else {
            progress.setReminderTime(null);
        }

        progressRepository.save(progress);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/report")
    public ResponseEntity<InputStreamResource> downloadReport() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElseThrow();

        List<HabitProgress> progressList = progressRepository.findByUser(currentUser);

        try {
            ByteArrayInputStream in = excelReportService.generateUserReport(progressList, username);

            HttpHeaders headers = new HttpHeaders();
            headers.add("Content-Disposition", "attachment; filename=habits_report.xlsx");

            return ResponseEntity
                    .ok()
                    .headers(headers)
                    .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                    .body(new InputStreamResource(in));
        } catch (IOException e) {
            throw new RuntimeException("Ошибка при генерации Excel файла", e);
        }
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateStatus(@PathVariable Long id, @RequestBody UpdateProgressStatusRequest request) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElseThrow();

        HabitProgress progress = progressRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Этап не найден"));

        if (!progress.getUser().getId().equals(currentUser.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Ошибка");
        }

        if (!"ACTIVE".equals(progress.getStatus())) {
            return ResponseEntity.badRequest().body("Можно изменить статус только у активного этапа");
        }

        String newStatus = request.getStatus();
        if (!"COMPLETED".equals(newStatus) && !"ABANDONED".equals(newStatus)) {
            return ResponseEntity.badRequest().body("Недопустимый статус.");
        }

        progress.setStatus(newStatus);
        progress.setCompletedDate(java.time.LocalDate.now());
        progressRepository.save(progress);

        return ResponseEntity.ok(mapToDto(progress));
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

    @GetMapping("/{id}/stats")
    public ResponseEntity<?> getProgressStats(@PathVariable Long id, @RequestParam(defaultValue = "30") int days) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElseThrow();

        HabitProgress progress = progressRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Этап не найден"));

        if (!progress.getUser().getId().equals(currentUser.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Ошибка");
        }

        LocalDate startDate = LocalDate.now().minusDays(days);
        List<HabitCompletion> completions = completionRepository.findCompletionsFromDate(progress, startDate);

        ProgressStatsDto stats = new ProgressStatsDto();
        stats.setProgressId(progress.getId());
        stats.setHabitName(progress.getHabit().getName());
        stats.setFrequency(progress.getHabit().getFrequency());
        stats.setTargetCount(progress.getHabit().getTargetCount());
        stats.setCurrentCountStreak(progress.getCurrentCountStreak());
        stats.setMaxCountStreak(progress.getMaxCountStreak());
        stats.setCurrentPeriodStreak(progress.getCurrentPeriodStreak());
        stats.setMaxPeriodStreak(progress.getMaxPeriodStreak());
        stats.setMissedCount(progress.getMissedCount());
        stats.setTotalCompletions(completions.size());

        Map<LocalDate, Long> groupedCompletions = completions.stream()
                .collect(Collectors.groupingBy(HabitCompletion::getCompletionDate, Collectors.counting()));

        List<ProgressStatsDto.DailyStat> dailyStats = new ArrayList<>();
        for (int i = 0; i <= days; i++) {
            LocalDate date = startDate.plusDays(i);
            Long count = groupedCompletions.getOrDefault(date, 0L);

            ProgressStatsDto.DailyStat dayStat = new ProgressStatsDto.DailyStat();
            dayStat.setDate(date);
            dayStat.setCompletedCount(count);
            dayStat.setIsGoalReached(count >= progress.getHabit().getTargetCount());

            dailyStats.add(dayStat);
        }
        stats.setDailyStats(dailyStats);

        return ResponseEntity.ok(stats);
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