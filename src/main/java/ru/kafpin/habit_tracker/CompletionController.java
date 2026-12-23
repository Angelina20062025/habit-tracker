package ru.kafpin.habit_tracker;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.kafpin.habit_tracker.dto.CreateCompletionRequest;
import ru.kafpin.habit_tracker.repository.HabitCompletionRepository;
import ru.kafpin.habit_tracker.repository.HabitProgressRepository;

import java.time.LocalDate;

@Tag(name = "Отметки выполнения", description = "Добавление отметок")
@RestController
@RequestMapping("/api/completions")
public class CompletionController {

    private final HabitProgressRepository progressRepository;
    private final HabitCompletionRepository completionRepository;
    private final ProgressService progressService;
    private static final Logger log = LoggerFactory.getLogger(CompletionController.class);

    public CompletionController(HabitProgressRepository progressRepository, HabitCompletionRepository completionRepository, ProgressService progressService) {
        this.progressRepository = progressRepository;
        this.completionRepository = completionRepository;
        this.progressService = progressService;
    }

    @Operation(summary = "Отметить выполнение привычки")
    @PostMapping
    public ResponseEntity<?> addCompletion(@RequestBody CreateCompletionRequest request) {
        HabitProgress progress = progressRepository.findById(request.getProgressId())
                .orElseThrow(() -> new RuntimeException("Этап не найден"));

        if (!"ACTIVE".equals(progress.getStatus())) {
            return ResponseEntity.badRequest().body("Этап не активен");
        }

        LocalDate today = LocalDate.now();
        long todayCount = completionRepository.countByProgressAndCompletionDateAndStatus(progress, today, "DONE");

        if (todayCount >= progress.getHabit().getTargetCount()) {
            log.warn("Пользователь {} достиг цели на сегодня по этапу {}", progress.getUser().getUsername(), progress.getId());
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Цель на сегодня достигнута");
        }

        HabitCompletion completion = new HabitCompletion();
        completion.setProgress(progress);
        completion.setCompletionDate(today);
        completion.setNote(request.getNote());
        completion.setStatus("DONE");
        completionRepository.save(completion);
        progressService.recalculateStats(progress);

        return ResponseEntity.status(HttpStatus.CREATED).body("Отметка добавлена");
    }
}