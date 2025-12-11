package com.givegita.quizreport.service;

import com.givegita.quizreport.model.ProcessedData;
import com.givegita.quizreport.model.ProcessedResult;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

@Service
public class ExcelGenerationService {
    
    private static final Logger logger = LoggerFactory.getLogger(ExcelGenerationService.class);
    
    /**
     * Generates Excel report with all quiz results
     * @param processedData Processed quiz data
     * @param totalMarks Total marks for the quiz
     * @param quizName Name of the quiz (optional)
     * @param quizDate Date of the quiz (optional)
     * @param outputPath Path where Excel file should be saved
     * @return File object of generated Excel
     */
    public File generateExcelReport(ProcessedData processedData, Integer totalMarks, 
                                     String quizName, String quizDate, String outputPath) throws IOException {
        logger.info("Generating Excel report at: {}", outputPath);
        
        Workbook workbook = new XSSFWorkbook();
        
        // Create modern professional styles
        CellStyle headerStyle = createModernHeaderStyle(workbook);
        CellStyle titleStyle = createTitleStyle(workbook);
        CellStyle quizNameStyle = createModernQuizNameStyle(workbook);
        CellStyle quizDateStyle = createModernQuizDateStyle(workbook);
        CellStyle dataStyle = createModernDataStyle(workbook);
        CellStyle rankDataStyle = createModernRankDataStyle(workbook);
        CellStyle fullMarksDataStyle = createModernFullMarksDataStyle(workbook);
        CellStyle fullMarksRankDataStyle = createModernFullMarksRankDataStyle(workbook);
        CellStyle top10DataStyle = createModernTop10DataStyle(workbook);
        CellStyle top10RankDataStyle = createModernTop10RankDataStyle(workbook);
        CellStyle top10RemarkStyle = createModernTop10RemarkStyle(workbook);
        CellStyle statsLabelStyle = createModernStatsLabelStyle(workbook);
        CellStyle statsValueStyle = createModernStatsValueStyle(workbook);
        
        // Create sheet with valid results
        Sheet sheet = workbook.createSheet("Quiz Results");
        
        int currentRow = 0;
        
        // Add Quiz Name if provided
        if (quizName != null && !quizName.trim().isEmpty()) {
            Row titleRow = sheet.createRow(currentRow++);
            Cell titleCell = titleRow.createCell(0);
            titleCell.setCellValue(quizName);
            titleCell.setCellStyle(quizNameStyle);
            sheet.addMergedRegion(new CellRangeAddress(currentRow - 1, currentRow - 1, 0, 4));
        }
        
        // Add Quiz Date if provided
        if (quizDate != null && !quizDate.trim().isEmpty()) {
            Row dateRow = sheet.createRow(currentRow++);
            Cell dateCell = dateRow.createCell(0);
            dateCell.setCellValue(quizDate);
            dateCell.setCellStyle(quizDateStyle);
            sheet.addMergedRegion(new CellRangeAddress(currentRow - 1, currentRow - 1, 0, 4));
        }
        
        // Create header row
        Row headerRow = sheet.createRow(currentRow++);
        String[] headers = {"Rank", "Name", "Marks", "Duration", "Remarks"};
        
        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }
        
        // Add data rows
        int top10StartRow = currentRow; // Track where Top 10 starts for merging
        int top10Count = 0; // Count actual Top 10 participants
        
        for (ProcessedResult result : processedData.getValidResults()) {
            Row row = sheet.createRow(currentRow++);
            
            // Check if this is a top 10 participant and if they got full marks
            boolean isTop10 = result.getRank() <= 10;
            boolean hasFullMarks = result.getMarks().equals(totalMarks);
            
            if (isTop10) {
                top10Count++;
            }
            
            // Determine styles based on conditions
            CellStyle rankStyle, dataStyleToUse;
            if (isTop10) {
                rankStyle = top10RankDataStyle;
                dataStyleToUse = top10DataStyle;
            } else if (hasFullMarks) {
                rankStyle = fullMarksRankDataStyle;
                dataStyleToUse = fullMarksDataStyle;
            } else {
                rankStyle = rankDataStyle;
                dataStyleToUse = dataStyle;
            }
            
            Cell cell0 = row.createCell(0);
            cell0.setCellValue(result.getRank());
            cell0.setCellStyle(rankStyle);
            
            Cell cell1 = row.createCell(1);
            cell1.setCellValue(result.getName());
            cell1.setCellStyle(dataStyleToUse);
            
            Cell cell2 = row.createCell(2);
            cell2.setCellValue(result.getMarks());
            cell2.setCellStyle(dataStyleToUse);
            
            Cell cell3 = row.createCell(3);
            cell3.setCellValue(result.getDuration());
            cell3.setCellStyle(dataStyleToUse);
            
            Cell cell4 = row.createCell(4);
            if (isTop10) {
                // For Top 10, we'll handle the "Topper" text after the loop with merging
                if (result.getRank() == 1) {
                    // Only set the value for the first Top 10 participant
                    cell4.setCellValue("Topper");
                }
                cell4.setCellStyle(top10RemarkStyle);
                // Increase row height for Top 10 participants to make merged cell more prominent
                row.setHeightInPoints(25);
            } else {
                cell4.setCellValue(result.getRemarks() != null ? result.getRemarks() : "");
                cell4.setCellStyle(dataStyleToUse);
            }
        }
        
        // Merge the Remark column for Top 10 participants if there are any
        if (top10Count > 1) {
            sheet.addMergedRegion(new CellRangeAddress(
                top10StartRow, // First row of Top 10
                top10StartRow + top10Count - 1, // Last row of Top 10
                4, // Remark column
                4  // Remark column
            ));
        }
        
        // Add statistics - starting from column 6 (2 cells after Remarks which is column 4)
        // and row 3 (3 cells from top: row 0=Quiz Name, row 1=Quiz Date, row 2=Header, row 3=first stat)
        int statsStartRow = 3; // 3 cells from top (0-indexed: 0, 1, 2 -> start at 3)
        int statsStartCol = 6; // 2 cells after Remarks (Remarks is column 4, so 6 is 2 cells after)
        
        // Total participants
        Row statsRow1 = sheet.getRow(statsStartRow);
        if (statsRow1 == null) {
            statsRow1 = sheet.createRow(statsStartRow);
        }
        Cell labelCell1 = statsRow1.createCell(statsStartCol);
        labelCell1.setCellValue("Total number of participants:");
        labelCell1.setCellStyle(statsLabelStyle);
        Cell valueCell1 = statsRow1.createCell(statsStartCol + 1);
        valueCell1.setCellValue(processedData.getTotalParticipants());
        valueCell1.setCellStyle(statsValueStyle);
        
        // Full marks achievers
        long fullMarksCount = processedData.getValidResults().stream()
                .filter(r -> r.getMarks().equals(totalMarks))
                .count();
        Row statsRow2 = sheet.getRow(statsStartRow + 1);
        if (statsRow2 == null) {
            statsRow2 = sheet.createRow(statsStartRow + 1);
        }
        Cell labelCell2 = statsRow2.createCell(statsStartCol);
        labelCell2.setCellValue("Total participants got full marks:");
        labelCell2.setCellStyle(statsLabelStyle);
        Cell valueCell2 = statsRow2.createCell(statsStartCol + 1);
        valueCell2.setCellValue(fullMarksCount);
        valueCell2.setCellStyle(statsValueStyle);
        
        // Auto-size columns for main data
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }
        
        // Set specific column widths for statistics columns to ensure text is visible
        sheet.setColumnWidth(statsStartCol, 8000); // "Total number of participants:" column
        sheet.setColumnWidth(statsStartCol + 1, 3000); // Value column
        
        // Ensure first few columns are wide enough for quiz name/date when merged
        sheet.setColumnWidth(0, Math.max(sheet.getColumnWidth(0), 4000));
        sheet.setColumnWidth(1, Math.max(sheet.getColumnWidth(1), 10000));
        sheet.setColumnWidth(2, Math.max(sheet.getColumnWidth(2), 3000));
        sheet.setColumnWidth(3, Math.max(sheet.getColumnWidth(3), 3000));
        sheet.setColumnWidth(4, Math.max(sheet.getColumnWidth(4), 10000)); // Significantly increased remark column width for square appearance
        
        // Create Data Analysis & Anomalies sheet
        createDataAnalysisSheet(workbook, processedData, totalMarks, quizName, quizDate);
        
        // Write to file
        File file = new File(outputPath);
        file.getParentFile().mkdirs();
        
        try (FileOutputStream fileOut = new FileOutputStream(file)) {
            workbook.write(fileOut);
        }
        
        workbook.close();
        
        logger.info("Excel report generated successfully with {} records", processedData.getValidResults().size());
        return file;
    }
    
    // Modern Professional Style Methods
    
    private CellStyle createModernHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 12);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.MEDIUM);
        style.setBorderTop(BorderStyle.MEDIUM);
        style.setBorderLeft(BorderStyle.MEDIUM);
        style.setBorderRight(BorderStyle.MEDIUM);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle createModernDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setFontHeightInPoints((short) 10);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.WHITE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle createModernRankDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setFontHeightInPoints((short) 10);
        font.setBold(true);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.PALE_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle createModernQuizNameStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 18);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.MEDIUM);
        style.setBorderTop(BorderStyle.MEDIUM);
        style.setBorderLeft(BorderStyle.MEDIUM);
        style.setBorderRight(BorderStyle.MEDIUM);
        return style;
    }

    private CellStyle createModernQuizDateStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 14);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.MEDIUM);
        style.setBorderTop(BorderStyle.MEDIUM);
        style.setBorderLeft(BorderStyle.MEDIUM);
        style.setBorderRight(BorderStyle.MEDIUM);
        return style;
    }

    private CellStyle createModernTop10DataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 12);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.GOLD.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.MEDIUM);
        style.setBorderTop(BorderStyle.MEDIUM);
        style.setBorderLeft(BorderStyle.MEDIUM);
        style.setBorderRight(BorderStyle.MEDIUM);
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle createModernTop10RankDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 12);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.GOLD.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.MEDIUM);
        style.setBorderTop(BorderStyle.MEDIUM);
        style.setBorderLeft(BorderStyle.MEDIUM);
        style.setBorderRight(BorderStyle.MEDIUM);
        return style;
    }

    private CellStyle createModernFullMarksDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 10);
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.LIGHT_GREEN.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        return style;
    }

    private CellStyle createModernFullMarksRankDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 10);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.LIGHT_GREEN.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private CellStyle createModernTop10RemarkStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 16);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.GOLD.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.MEDIUM);
        style.setBorderTop(BorderStyle.MEDIUM);
        style.setBorderLeft(BorderStyle.MEDIUM);
        style.setBorderRight(BorderStyle.MEDIUM);
        return style;
    }

    private CellStyle createModernStatsLabelStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 11);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.DARK_GREEN.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.MEDIUM);
        style.setBorderTop(BorderStyle.MEDIUM);
        style.setBorderLeft(BorderStyle.MEDIUM);
        style.setBorderRight(BorderStyle.MEDIUM);
        return style;
    }

    private CellStyle createModernStatsValueStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 11);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.LIGHT_GREEN.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.MEDIUM);
        style.setBorderTop(BorderStyle.MEDIUM);
        style.setBorderLeft(BorderStyle.MEDIUM);
        style.setBorderRight(BorderStyle.MEDIUM);
        return style;
    }
    
    // Keep original title style method unchanged
    private CellStyle createTitleStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 14);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        return style;
    }
    
    // Data Analysis & Anomalies Sheet Creation
    private void createDataAnalysisSheet(Workbook workbook, ProcessedData processedData, Integer totalMarks, String quizName, String quizDate) {
        Sheet analysisSheet = workbook.createSheet("Data Analysis & Anomalies");
        
        // Create styles for analysis sheet
        CellStyle titleStyle = createAnalysisTitleStyle(workbook);
        CellStyle sectionHeaderStyle = createAnalysisSectionHeaderStyle(workbook);
        CellStyle warningHeaderStyle = createWarningHeaderStyle(workbook);
        CellStyle warningDataStyle = createWarningDataStyle(workbook);
        CellStyle successStyle = createSuccessStyle(workbook);
        CellStyle dataHeaderStyle = createDataHeaderStyle(workbook);
        
        int currentRow = 0;
        
        // Main title
        Row titleRow = analysisSheet.createRow(currentRow++);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("DATA ANALYSIS & ANOMALIES");
        titleCell.setCellStyle(titleStyle);
        analysisSheet.addMergedRegion(new CellRangeAddress(currentRow - 1, currentRow - 1, 0, 4));
        titleRow.setHeightInPoints(30);
        
        // Quiz info if provided
        if (quizName != null && !quizName.trim().isEmpty()) {
            Row quizRow = analysisSheet.createRow(currentRow++);
            Cell quizCell = quizRow.createCell(0);
            quizCell.setCellValue("Quiz: " + quizName);
            quizCell.setCellStyle(sectionHeaderStyle);
            analysisSheet.addMergedRegion(new CellRangeAddress(currentRow - 1, currentRow - 1, 0, 4));
        }
        
        if (quizDate != null && !quizDate.trim().isEmpty()) {
            Row dateRow = analysisSheet.createRow(currentRow++);
            Cell dateCell = dateRow.createCell(0);
            dateCell.setCellValue("Date: " + quizDate);
            dateCell.setCellStyle(sectionHeaderStyle);
            analysisSheet.addMergedRegion(new CellRangeAddress(currentRow - 1, currentRow - 1, 0, 4));
        }
        
        currentRow++; // Add spacing
        
        // Section 1: Rapid Completion Alerts
        Row section1Row = analysisSheet.createRow(currentRow++);
        Cell section1Cell = section1Row.createCell(0);
        section1Cell.setCellValue("1. RAPID COMPLETION ALERTS");
        section1Cell.setCellStyle(warningHeaderStyle);
        analysisSheet.addMergedRegion(new CellRangeAddress(currentRow - 1, currentRow - 1, 0, 4));
        section1Row.setHeightInPoints(25);
        
        Row descRow1 = analysisSheet.createRow(currentRow++);
        Cell descCell1 = descRow1.createCell(0);
        descCell1.setCellValue(String.format("Participants who completed the quiz in under %d seconds (<%d×5)", totalMarks * 5, totalMarks));
        descCell1.setCellStyle(sectionHeaderStyle);
        analysisSheet.addMergedRegion(new CellRangeAddress(currentRow - 1, currentRow - 1, 0, 4));
        
        if (processedData.getFastAttemptedResults().isEmpty()) {
            Row noIssuesRow = analysisSheet.createRow(currentRow++);
            Cell noIssuesCell = noIssuesRow.createCell(0);
            noIssuesCell.setCellValue("No rapid completion issues detected");
            noIssuesCell.setCellStyle(successStyle);
        } else {
            // Add table headers
            Row headerRow1 = analysisSheet.createRow(currentRow++);
            String[] headers1 = {"Name", "Score", "Duration", "Status"};
            for (int i = 0; i < headers1.length; i++) {
                Cell headerCell = headerRow1.createCell(i);
                headerCell.setCellValue(headers1[i]);
                headerCell.setCellStyle(dataHeaderStyle);
            }
            
            // Add data
            for (ProcessedResult result : processedData.getFastAttemptedResults()) {
                Row dataRow = analysisSheet.createRow(currentRow++);
                dataRow.createCell(0).setCellValue(result.getName());
                dataRow.createCell(1).setCellValue(result.getMarks());
                dataRow.createCell(2).setCellValue(result.getDuration());
                dataRow.createCell(3).setCellValue("Rapid Completion");
                
                for (int i = 0; i < 4; i++) {
                    dataRow.getCell(i).setCellStyle(warningDataStyle);
                }
            }
        }
        
        currentRow++; // Add spacing
        
        // Section 2: Multiple Attempt Detection
        Row section2Row = analysisSheet.createRow(currentRow++);
        Cell section2Cell = section2Row.createCell(0);
        section2Cell.setCellValue("2. MULTIPLE ATTEMPT DETECTION");
        section2Cell.setCellStyle(warningHeaderStyle);
        analysisSheet.addMergedRegion(new CellRangeAddress(currentRow - 1, currentRow - 1, 0, 4));
        section2Row.setHeightInPoints(25);
        
        Row descRow2 = analysisSheet.createRow(currentRow++);
        Cell descCell2 = descRow2.createCell(0);
        descCell2.setCellValue("Participants who attempted the quiz multiple times (only first attempt counted)");
        descCell2.setCellStyle(sectionHeaderStyle);
        analysisSheet.addMergedRegion(new CellRangeAddress(currentRow - 1, currentRow - 1, 0, 4));
        
        if (processedData.getDuplicateNames().isEmpty()) {
            Row noDuplicatesRow = analysisSheet.createRow(currentRow++);
            Cell noDuplicatesCell = noDuplicatesRow.createCell(0);
            noDuplicatesCell.setCellValue("No duplicate attempts detected");
            noDuplicatesCell.setCellStyle(successStyle);
        } else {
            for (String name : processedData.getDuplicateNames()) {
                Row duplicateRow = analysisSheet.createRow(currentRow++);
                Cell duplicateCell = duplicateRow.createCell(0);
                duplicateCell.setCellValue(name);
                duplicateCell.setCellStyle(warningDataStyle);
                
                Cell statusCell = duplicateRow.createCell(1);
                statusCell.setCellValue("Multiple attempts detected");
                statusCell.setCellStyle(warningDataStyle);
            }
        }
        
        currentRow++; // Add spacing
        
        // Section 3: Data Integrity Issues
        Row section3Row = analysisSheet.createRow(currentRow++);
        Cell section3Cell = section3Row.createCell(0);
        section3Cell.setCellValue("3. DATA INTEGRITY ISSUES");
        section3Cell.setCellStyle(warningHeaderStyle);
        analysisSheet.addMergedRegion(new CellRangeAddress(currentRow - 1, currentRow - 1, 0, 4));
        section3Row.setHeightInPoints(25);
        
        Row descRow3 = analysisSheet.createRow(currentRow++);
        Cell descCell3 = descRow3.createCell(0);
        descCell3.setCellValue("Participants with invalid or incomplete data (missing scores/duration)");
        descCell3.setCellStyle(sectionHeaderStyle);
        analysisSheet.addMergedRegion(new CellRangeAddress(currentRow - 1, currentRow - 1, 0, 4));
        
        if (processedData.getNullMarksDurationNames().isEmpty()) {
            Row noDataIssuesRow = analysisSheet.createRow(currentRow++);
            Cell noDataIssuesCell = noDataIssuesRow.createCell(0);
            noDataIssuesCell.setCellValue("All data is valid and complete");
            noDataIssuesCell.setCellStyle(successStyle);
        } else {
            for (String name : processedData.getNullMarksDurationNames()) {
                Row invalidRow = analysisSheet.createRow(currentRow++);
                Cell invalidCell = invalidRow.createCell(0);
                invalidCell.setCellValue(name);
                invalidCell.setCellStyle(warningDataStyle);
                
                Cell issueCell = invalidRow.createCell(1);
                issueCell.setCellValue("Invalid/incomplete data");
                issueCell.setCellStyle(warningDataStyle);
            }
        }
        
        // Auto-size columns
        for (int i = 0; i < 5; i++) {
            analysisSheet.autoSizeColumn(i);
            // Ensure minimum width
            int currentWidth = analysisSheet.getColumnWidth(i);
            int minWidth = i == 0 ? 8000 : 4000; // First column wider
            analysisSheet.setColumnWidth(i, Math.max(currentWidth, minWidth));
        }
    }
    
    // Analysis Sheet Style Methods
    private CellStyle createAnalysisTitleStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 16);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.DARK_RED.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.MEDIUM);
        style.setBorderTop(BorderStyle.MEDIUM);
        style.setBorderLeft(BorderStyle.MEDIUM);
        style.setBorderRight(BorderStyle.MEDIUM);
        return style;
    }
    
    private CellStyle createAnalysisSectionHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 11);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }
    
    private CellStyle createWarningHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 12);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.ORANGE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.MEDIUM);
        style.setBorderTop(BorderStyle.MEDIUM);
        style.setBorderLeft(BorderStyle.MEDIUM);
        style.setBorderRight(BorderStyle.MEDIUM);
        return style;
    }
    
    private CellStyle createWarningDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setFontHeightInPoints((short) 10);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.LIGHT_ORANGE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }
    
    private CellStyle createSuccessStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 11);
        font.setColor(IndexedColors.DARK_GREEN.getIndex());
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.LIGHT_GREEN.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }
    
    private CellStyle createDataHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 10);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.GREY_80_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setBorderBottom(BorderStyle.MEDIUM);
        style.setBorderTop(BorderStyle.MEDIUM);
        style.setBorderLeft(BorderStyle.MEDIUM);
        style.setBorderRight(BorderStyle.MEDIUM);
        return style;
    }
}
