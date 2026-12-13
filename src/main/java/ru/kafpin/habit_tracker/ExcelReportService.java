package ru.kafpin.habit_tracker;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import ru.kafpin.habit_tracker.HabitProgress;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

@Service
public class ExcelReportService {

    public ByteArrayInputStream generateUserReport(List<HabitProgress> progressList, String username) throws IOException {
        String[] columns = {"Привычка", "Статус", "Текущая серия (дни)", "Макс. серия (дни)", "Пропуски подряд", "Дата начала"};

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Отчет по привычкам");

            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());

            CellStyle headerCellStyle = workbook.createCellStyle();
            headerCellStyle.setFont(headerFont);
            headerCellStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerCellStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerCellStyle);
            }

            int rowIdx = 1;
            for (HabitProgress progress : progressList) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(progress.getHabit().getName());
                row.createCell(1).setCellValue(progress.getStatus());
                row.createCell(2).setCellValue(progress.getCurrentPeriodStreak());
                row.createCell(3).setCellValue(progress.getMaxPeriodStreak());
                row.createCell(4).setCellValue(progress.getMissedCount());
                row.createCell(5).setCellValue(progress.getStartDate().toString());
            }

            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return new ByteArrayInputStream(out.toByteArray());
        }
    }
}