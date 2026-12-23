package ru.kafpin.habit_tracker;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import ru.kafpin.habit_tracker.HabitProgress;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ExcelReportServiceTest {

    @Test
    void generateUserReport() throws Exception {
        Habit habit = new Habit();
        habit.setName("Пить воду");

        HabitProgress progress = new HabitProgress();
        progress.setHabit(habit);
        progress.setStatus("ACTIVE");
        progress.setCurrentPeriodStreak(2);
        progress.setMaxPeriodStreak(5);
        progress.setMissedCount(1);
        progress.setStartDate(LocalDate.of(2026, 1, 1));

        ExcelReportService service = new ExcelReportService();
        ByteArrayInputStream in = service.generateUserReport(List.of(progress), "testuser");

        byte[] bytes = in.readAllBytes();
        assertTrue(bytes.length > 0);

        try (XSSFWorkbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet sheet = wb.getSheetAt(0);
            Row row = sheet.getRow(1);
            assertEquals("Пить воду", row.getCell(0).getStringCellValue());
            assertEquals("ACTIVE", row.getCell(1).getStringCellValue());
        }
    }
}