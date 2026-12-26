package ru.kafpin.habit_tracker;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.kafpin.habit_tracker.repository.CategoryRepository;
import ru.kafpin.habit_tracker.repository.HabitProgressRepository;
import ru.kafpin.habit_tracker.repository.HabitRepository;
import ru.kafpin.habit_tracker.repository.UserRepository;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@Controller
public class WebController {

    private final UserRepository userRepository;
    private final HabitRepository habitRepository;
    private final HabitProgressRepository progressRepository;
    private final CategoryRepository categoryRepository;
    private static final Logger log = LoggerFactory.getLogger(WebController.class);

    public WebController(UserRepository userRepository,
                         HabitRepository habitRepository,
                         HabitProgressRepository progressRepository,
                         CategoryRepository categoryRepository) {
        this.userRepository = userRepository;
        this.habitRepository = habitRepository;
        this.progressRepository = progressRepository;
        this.categoryRepository = categoryRepository;
    }

    @GetMapping("/login")
    public String loginPage() { return "login"; }

    @GetMapping("/")
    public String root() { return "redirect:/admin"; }

    @GetMapping("/admin")
    public String adminPanel(Model model) {
        List<HabitProgress> all = progressRepository.findAll();

        model.addAttribute("totalUsers", userRepository.count());
        model.addAttribute("totalHabits", habitRepository.count());
        model.addAttribute("totalProgress", all.size());
        model.addAttribute("activeCount", all.stream().filter(p -> "ACTIVE".equals(p.getStatus())).count());
        model.addAttribute("completedCount", all.stream().filter(p -> "COMPLETED".equals(p.getStatus())).count());
        model.addAttribute("abandonedCount", all.stream().filter(p -> "ABANDONED".equals(p.getStatus())).count());
        model.addAttribute("totalMissed", all.stream()
                .mapToInt(p -> p.getMissedCount() == null ? 0 : p.getMissedCount()).sum());

        Map<Long, List<HabitProgress>> byHabit = all.stream()
                .collect(Collectors.groupingBy(p -> p.getHabit().getId()));

        List<Map<String, Object>> missedByHabit = new ArrayList<>();
        for (Map.Entry<Long, List<HabitProgress>> e : byHabit.entrySet()) {
            HabitProgress sample = e.getValue().get(0);
            double avg = e.getValue().stream()
                    .mapToInt(p -> p.getMissedCount() == null ? 0 : p.getMissedCount())
                    .average().orElse(0);
            int max = e.getValue().stream()
                    .mapToInt(p -> p.getMissedCount() == null ? 0 : p.getMissedCount())
                    .max().orElse(0);
            Map<String, Object> row = new HashMap<>();
            row.put("habitName", sample.getHabit().getName());
            row.put("frequency", "DAILY".equals(sample.getHabit().getFrequency()) ? "Ежедневно" : "Еженедельно");
            row.put("avgMissed", Math.round(avg * 10.0) / 10.0);
            row.put("maxMissed", max);
            missedByHabit.add(row);
        }
        model.addAttribute("missedByHabit", missedByHabit);

        return "admin_dashboard";
    }

    @GetMapping("/admin/users")
    public String userList(Model model) {
        model.addAttribute("users", userRepository.findAll());
        return "admin_users";
    }

    @PostMapping("/admin/users/{id}/toggle")
    public String toggleUser(@PathVariable Long id) {
        User user = userRepository.findById(id).orElseThrow();
        user.setIsActive(!Boolean.TRUE.equals(user.getIsActive()));
        userRepository.save(user);
        String admin = SecurityContextHolder.getContext().getAuthentication().getName();
        log.info("Администратор {} {} пользователя {}", admin,
                Boolean.TRUE.equals(user.getIsActive()) ? "разблокировал" : "заблокировал",
                user.getUsername());
        return "redirect:/admin/users";
    }

    @GetMapping("/admin/habits")
    public String habitList(Model model) {
        model.addAttribute("habits", habitRepository.findByIsDeletedFalse());
        model.addAttribute("categories", categoryRepository.findByIsDeletedFalse());
        return "admin_habits";
    }

    @PostMapping("/admin/habits/create")
    public String createTemplateHabit(@RequestParam String name,
                                      @RequestParam(required = false) String description,
                                      @RequestParam String frequency,
                                      @RequestParam Integer targetCount,
                                      @RequestParam(required = false) Long categoryId) {
        String adminUsername = org.springframework.security.core.context.SecurityContextHolder
                .getContext().getAuthentication().getName();
        User admin = userRepository.findByUsername(adminUsername).orElseThrow();

        Habit habit = new Habit();
        habit.setName(name);
        habit.setDescription(description);
        habit.setFrequency(frequency);
        habit.setTargetCount(targetCount);
        if (categoryId != null) {
            habit.setCategory(categoryRepository.findById(categoryId).orElse(null));
        }
        habit.setCreatedBy(admin);
        habitRepository.save(habit);
        return "redirect:/admin/habits";
    }

    @PostMapping("/admin/categories/create")
    public String createCategory(@RequestParam String name) {
        if (categoryRepository.existsByNameAndIsSystemTrue(name.trim())) {
            return "redirect:/admin/habits?error=category_exists";
        }

        Category category = new Category();
        category.setName(name.trim());
        category.setIsSystem(true);
        category.setCreatedBy(null);
        categoryRepository.save(category);
        log.info("Создана системная категория '{}'", name);
        return "redirect:/admin/habits";
    }

    @PostMapping("/admin/habits/{id}/edit")
    public String editHabit(@PathVariable Long id,
                            @RequestParam String name,
                            @RequestParam(required = false) String description,
                            @RequestParam String frequency,
                            @RequestParam Integer targetCount,
                            @RequestParam(required = false) Long categoryId) {
        Habit habit = habitRepository.findById(id).orElseThrow();
        if (habit.getCreatedBy() != null && !habit.getCreatedBy().getRole().name().equals("ROLE_ADMIN")) {
            return "redirect:/admin/habits?error=not_system";
        }
        habit.setName(name);
        habit.setDescription(description);
        habit.setFrequency(frequency);
        habit.setTargetCount(targetCount);
        if (categoryId != null) {
            habit.setCategory(categoryRepository.findById(categoryId).orElse(null));
        } else {
            habit.setCategory(null);
        }
        habitRepository.save(habit);
        return "redirect:/admin/habits";
    }

    @PostMapping("/admin/habits/{id}/delete")
    public String deleteHabit(@PathVariable Long id) {
        Habit habit = habitRepository.findById(id).orElseThrow();
        if (habit.getCreatedBy() != null && !habit.getCreatedBy().getRole().name().equals("ROLE_ADMIN")) {
            return "redirect:/admin/habits?error=not_system";
        }
        habit.setIsDeleted(true);
        habitRepository.save(habit);
        return "redirect:/admin/habits";
    }

    @PostMapping("/admin/categories/{id}/edit")
    public String editCategory(@PathVariable Long id, @RequestParam String name) {
        Category category = categoryRepository.findById(id).orElseThrow();
        if (!Boolean.TRUE.equals(category.getIsSystem())) {
            return "redirect:/admin/habits?error=not_system";
        }
        category.setName(name.trim());
        categoryRepository.save(category);
        return "redirect:/admin/habits";
    }

    @PostMapping("/admin/categories/{id}/delete")
    public String deleteCategory(@PathVariable Long id) {
        Category category = categoryRepository.findById(id).orElseThrow();
        if (!Boolean.TRUE.equals(category.getIsSystem())) {
            return "redirect:/admin/habits?error=not_system";
        }
        category.setIsDeleted(true);
        categoryRepository.save(category);
        return "redirect:/admin/habits";
    }

    @GetMapping("/admin/report")
    public ResponseEntity<byte[]> downloadAdminReport() throws IOException {
        List<HabitProgress> all = progressRepository.findAll();

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet summary = workbook.createSheet("Сводка");
            Row sHeader = summary.createRow(0);
            sHeader.createCell(0).setCellValue("Показатель");
            sHeader.createCell(1).setCellValue("Значение");

            int r = 1;
            sHeader.getRowNum();

            String[][] summaryRows = {
                    {"Пользователей", String.valueOf(userRepository.count())},
                    {"Привычек в системе", String.valueOf(habitRepository.count())},
                    {"Всего этапов", String.valueOf(all.size())},
                    {"Активных этапов", String.valueOf(all.stream().filter(p -> "ACTIVE".equals(p.getStatus())).count())},
                    {"Освоено", String.valueOf(all.stream().filter(p -> "COMPLETED".equals(p.getStatus())).count())},
                    {"Брошено", String.valueOf(all.stream().filter(p -> "ABANDONED".equals(p.getStatus())).count())},
                    {"Пропусков (сумма)", String.valueOf(all.stream()
                            .mapToInt(p -> p.getMissedCount() == null ? 0 : p.getMissedCount()).sum())}
            };
            for (String[] rowData : summaryRows) {
                Row row = summary.createRow(r++);
                row.createCell(0).setCellValue(rowData[0]);
                row.createCell(1).setCellValue(rowData[1]);
            }
            summary.autoSizeColumn(0);
            summary.autoSizeColumn(1);

            Sheet details = workbook.createSheet("Этапы");
            Row dHeader = details.createRow(0);
            dHeader.createCell(0).setCellValue("Привычка");
            dHeader.createCell(1).setCellValue("Частота");
            dHeader.createCell(2).setCellValue("Статус");
            dHeader.createCell(3).setCellValue("Пропуски");
            dHeader.createCell(4).setCellValue("Текущая серия периодов");
            dHeader.createCell(5).setCellValue("Макс. серия периодов");
            dHeader.createCell(6).setCellValue("Дата начала");

            int rowIdx = 1;
            for (HabitProgress p : all) {
                Row row = details.createRow(rowIdx++);
                row.createCell(0).setCellValue(p.getHabit().getName());
                row.createCell(1).setCellValue("DAILY".equals(p.getHabit().getFrequency()) ? "Ежедневно" : "Еженедельно");
                row.createCell(2).setCellValue(p.getStatus());
                row.createCell(3).setCellValue(p.getMissedCount() == null ? 0 : p.getMissedCount());
                row.createCell(4).setCellValue(p.getCurrentPeriodStreak() == null ? 0 : p.getCurrentPeriodStreak());
                row.createCell(5).setCellValue(p.getMaxPeriodStreak() == null ? 0 : p.getMaxPeriodStreak());
                row.createCell(6).setCellValue(p.getStartDate() == null ? "" : p.getStartDate().toString());
            }
            for (int i = 0; i <= 6; i++) details.autoSizeColumn(i);

            workbook.write(out);

            HttpHeaders headers = new HttpHeaders();
            headers.add("Content-Disposition", "attachment; filename=admin_report.xlsx");
            headers.setContentType(MediaType.parseMediaType(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));

            return ResponseEntity.ok().headers(headers).body(out.toByteArray());
        }
    }
}