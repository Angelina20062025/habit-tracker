package ru.kafpin.habit_tracker;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import ru.kafpin.habit_tracker.dto.CreateHabitRequest;
import ru.kafpin.habit_tracker.dto.HabitDto;
import ru.kafpin.habit_tracker.repository.CategoryRepository;
import ru.kafpin.habit_tracker.repository.HabitRepository;
import ru.kafpin.habit_tracker.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.List;
import java.util.stream.Collectors;

@Tag(name = "Привычки", description = "Список и создание привычек")
@RestController
@RequestMapping("/api/habits")
public class HabitController {

    private final HabitRepository habitRepository;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private static final Logger log = LoggerFactory.getLogger(HabitController.class);

    public HabitController(HabitRepository habitRepository, UserRepository userRepository, CategoryRepository categoryRepository) {
        this.habitRepository = habitRepository;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
    }

    @Operation(summary = "Список доступных привычек")
    @GetMapping
    public ResponseEntity<List<HabitDto>> getAvailableHabits(
            @RequestParam(required = false) String frequency,
            @RequestParam(required = false) Long categoryId) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElseThrow();

        List<Habit> habits = habitRepository.findAvailableForUser(currentUser, Role.ROLE_ADMIN);

        if (frequency != null && !frequency.isBlank()) {
            habits = habits.stream()
                    .filter(h -> frequency.equalsIgnoreCase(h.getFrequency()))
                    .collect(Collectors.toList());
        }
        if (categoryId != null) {
            habits = habits.stream()
                    .filter(h -> h.getCategory() != null && h.getCategory().getId().equals(categoryId))
                    .collect(Collectors.toList());
        }

        List<HabitDto> result = habits.stream().map(this::mapToDto).collect(Collectors.toList());
        log.info("Пользователь {} запросил привычки (frequency={}, categoryId={}), найдено: {}",
                username, frequency, categoryId, result.size());
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Создать личную привычку")
    @PostMapping
    public ResponseEntity<?> createHabit(@RequestBody CreateHabitRequest request) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userRepository.findByUsername(username).orElseThrow();

        Habit habit = new Habit();
        habit.setName(request.getName());
        habit.setDescription(request.getDescription());
        habit.setTargetCount(request.getTargetCount() != null ? request.getTargetCount() : 1);
        habit.setFrequency(request.getFrequency());
        habit.setWeekdays(request.getWeekdays());
        habit.setCreatedBy(currentUser);

        if (request.getCategoryId() != null) {
            Category category = categoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new RuntimeException("Категория не найдена"));
            habit.setCategory(category);
        }

        habitRepository.save(habit);
        log.info("Пользователь {} создал привычку '{}' (id={})", username, habit.getName(), habit.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapToDto(habit));
    }

    private HabitDto mapToDto(Habit habit) {
        HabitDto dto = new HabitDto();
        dto.setId(habit.getId());
        dto.setName(habit.getName());
        dto.setDescription(habit.getDescription());
        dto.setTargetCount(habit.getTargetCount());
        dto.setFrequency(habit.getFrequency());
        dto.setWeekdays(habit.getWeekdays());
        
        if (habit.getCategory() != null) {
            dto.setCategoryId(habit.getCategory().getId());
            dto.setCategoryName(habit.getCategory().getName());
        }

        boolean isAdmin = habit.getCreatedBy() != null && habit.getCreatedBy().getRole().name().equals("ROLE_ADMIN");
        dto.setTemplate(isAdmin || habit.getCreatedBy() == null);

        return dto;
    }
}