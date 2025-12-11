package com.givegita.quizreport.service;

import com.givegita.quizreport.model.ProcessedData;
import com.givegita.quizreport.model.ProcessedResult;
import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.io.font.constants.StandardFonts;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;
import org.jfree.data.general.DefaultPieDataset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.annotation.Scope;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.stream.Collectors;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import com.itextpdf.kernel.colors.Color;
import com.itextpdf.kernel.colors.DeviceRgb;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.LineSeparator;
import com.itextpdf.layout.element.Div;
import com.itextpdf.layout.properties.HorizontalAlignment;
import com.itextpdf.layout.properties.VerticalAlignment;
import com.itextpdf.layout.properties.Property;
import com.itextpdf.layout.properties.BorderRadius;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
@Scope("prototype")
public class PdfGenerationService {
    
    private static final Logger logger = LoggerFactory.getLogger(PdfGenerationService.class);

    // Modern color scheme
    private static final Color PRIMARY_BLUE = new DeviceRgb(37, 99, 235);      // #2563eb
    private static final Color SECONDARY_BLUE = new DeviceRgb(59, 130, 246);   // #3b82f6
    private static final Color LIGHT_BLUE = new DeviceRgb(239, 246, 255);      // #eff6ff
    private static final Color ACCENT_GREEN = new DeviceRgb(34, 197, 94);      // #22c55e
    private static final Color ACCENT_ORANGE = new DeviceRgb(249, 115, 22);    // #f97316
    private static final Color ACCENT_RED = new DeviceRgb(239, 68, 68);        // #ef4444
    private static final Color GRAY_50 = new DeviceRgb(249, 250, 251);         // #f9fafb
    private static final Color GRAY_100 = new DeviceRgb(243, 244, 246);        // #f3f4f6
    private static final Color GRAY_600 = new DeviceRgb(75, 85, 99);           // #4b5563
    private static final Color GRAY_800 = new DeviceRgb(31, 41, 55);           // #1f2937

    private static final String[] CLASSPATH_FONT_CANDIDATES = {
            "fonts/NotoSansDevanagari-Regular.ttf",
            "fonts/Nirmala.ttf",
            "fonts/Mangal.ttf"
    };
    
    /**
     * Create Unicode font for Hindi/Devanagari support for each PDF document
     */
    private PdfFont createUnicodeFont() {
        try {
            return resolveUnicodeFont();
        } catch (Exception e) {
            logger.warn("Could not load Devanagari capable font, using default: {}", e.getMessage());
            try {
                return PdfFontFactory.createFont();
            } catch (Exception ex) {
                logger.error("Fatal: Could not create any font", ex);
                throw new RuntimeException("Font creation failed", ex);
            }
        }
    }

    private PdfFont resolveUnicodeFont() throws IOException {
        for (String resourcePath : CLASSPATH_FONT_CANDIDATES) {
            PdfFont font = loadFontFromClasspath(resourcePath);
            if (font != null) {
                logger.info("Using PDF font from classpath resource: {}", resourcePath);
                return font;
            }
        }

        for (Path systemFont : getSystemFontCandidates()) {
            PdfFont font = loadFontFromFile(systemFont);
            if (font != null) {
                logger.info("Using PDF font from filesystem: {}", systemFont);
                return font;
            }
        }

        throw new IOException("No Devanagari capable font found");
    }

    private PdfFont loadFontFromClasspath(String resourcePath) {
        ClassPathResource resource = new ClassPathResource(resourcePath);
        if (!resource.exists()) {
            return null;
        }
        try (InputStream inputStream = resource.getInputStream()) {
            byte[] fontBytes = inputStream.readAllBytes();
            return PdfFontFactory.createFont(
                fontBytes,
                PdfEncodings.IDENTITY_H,
                PdfFontFactory.EmbeddingStrategy.PREFER_EMBEDDED
            );
        } catch (IOException e) {
            logger.warn("Failed to load font from classpath {}: {}", resourcePath, e.getMessage());
            return null;
        }
    }

    private PdfFont loadFontFromFile(Path fontPath) {
        if (fontPath == null || !Files.exists(fontPath)) {
            return null;
        }
        try {
            return PdfFontFactory.createFont(
                    fontPath.toString(),
                    PdfEncodings.IDENTITY_H,
                    PdfFontFactory.EmbeddingStrategy.PREFER_EMBEDDED
            );
        } catch (IOException e) {
            logger.warn("Failed to load font from path {}: {}", fontPath, e.getMessage());
            return null;
        }
    }

    private List<Path> getSystemFontCandidates() {
        List<Path> candidates = new ArrayList<>();
        String osName = System.getProperty("os.name", "").toLowerCase();

        if (osName.contains("win")) {
            String windowsDir = System.getenv("WINDIR");
            if (windowsDir != null) {
                Path fontsDir = Paths.get(windowsDir, "Fonts");
                candidates.add(fontsDir.resolve("Nirmala.ttf"));
                candidates.add(fontsDir.resolve("Mangal.ttf"));
                candidates.add(fontsDir.resolve("NotoSansDevanagari-Regular.ttf"));
                candidates.add(fontsDir.resolve("Kokila.ttf"));
            }
        } else if (osName.contains("mac")) {
            candidates.add(Paths.get("/System/Library/Fonts/Supplemental/Nirmala.ttf"));
            candidates.add(Paths.get("/System/Library/Fonts/Supplemental/Mangal.ttf"));
        } else {
            candidates.add(Paths.get("/usr/share/fonts/truetype/noto/NotoSansDevanagari-Regular.ttf"));
            candidates.add(Paths.get("/usr/share/fonts/truetype/lohit-devanagari/Lohit-Devanagari.ttf"));
        }

        candidates.add(Paths.get(System.getProperty("user.home", ""), ".fonts", "NotoSansDevanagari-Regular.ttf"));
        return candidates;
    }
    
    /**
     * Generates PDF report with 3 pages
     * @param processedData Processed quiz data
     * @param totalMarks Total marks for the quiz
     * @param quizName Name of the quiz (optional)
     * @param quizDate Date of the quiz (optional)
     * @param outputPath Path where PDF should be saved
     * @return File object of generated PDF
     */
    public File generatePdfReport(ProcessedData processedData, Integer totalMarks, 
                                   String quizName, String quizDate, String outputPath) throws IOException {
        logger.info("Generating PDF report at: {}", outputPath);
        
        File file = new File(outputPath);
        file.getParentFile().mkdirs();
        
        PdfWriter writer = new PdfWriter(new FileOutputStream(file));
        PdfDocument pdfDoc = new PdfDocument(writer);
        Document document = new Document(pdfDoc, PageSize.A4);
        // Reduce page margins slightly to give more space for the Top 10 table
        document.setMargins(18, 18, 16, 18);
        
        // Create a fresh font instance for this document
        PdfFont unicodeFont = createUnicodeFont();
        
        // Page 1: Top 10 + Statistics + Pie Chart
        generatePage1(document, processedData, totalMarks, quizName, quizDate, unicodeFont);
        
        // Page 2: Full Marks Recipients
        generatePage2(document, processedData, totalMarks, unicodeFont);
        
        // Page 3: Anomalies (Suspicious, Duplicates, Null Duration)
        generatePage3(document, processedData, totalMarks, unicodeFont);
        
        document.close();
        
        logger.info("PDF report generated successfully");
        return file;
    }
    
    private void generatePage1(Document document, ProcessedData processedData, Integer totalMarks, 
                                String quizName, String quizDate, PdfFont unicodeFont) throws IOException {
        
        // Professional Header Section
        addModernHeader(document, quizName, quizDate, unicodeFont);
        
        // Statistics Cards Section
        addStatisticsCards(document, processedData, totalMarks, unicodeFont);
        
        // Top 10 Section with modern table design
        addTop10Section(document, processedData, unicodeFont);
    }
    
    private void addModernHeader(Document document, String quizName, String quizDate, PdfFont unicodeFont) {
        // Compact header container
        Div headerDiv = new Div();
        headerDiv.setBackgroundColor(PRIMARY_BLUE)
            .setPadding(10)
            .setMarginBottom(12)
            .setBorderRadius(new BorderRadius(6));
        
        // Quiz name if provided - BOLD and prominent
        if (quizName != null && !quizName.trim().isEmpty()) {
            Paragraph quizNamePara = new Paragraph(quizName)
                .setFont(unicodeFont)
                .setFontSize(16)
                .setBold()
                .setFontColor(ColorConstants.WHITE)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginBottom(3);
            headerDiv.add(quizNamePara);
        } else {
            // Fallback title
            Paragraph mainTitle = new Paragraph("QUIZ PERFORMANCE REPORT")
                .setFont(unicodeFont)
                .setFontSize(16)
                .setBold()
                .setFontColor(ColorConstants.WHITE)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginBottom(3);
            headerDiv.add(mainTitle);
        }
        
        // Date and generation info - smaller
        String dateInfo = quizDate != null && !quizDate.trim().isEmpty() ? 
            "Quiz Date: " + quizDate : "Report Generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy"));
        
        Paragraph datePara = new Paragraph(dateInfo)
            .setFont(unicodeFont)
            .setFontSize(10)
            .setFontColor(new DeviceRgb(200, 220, 255))
            .setTextAlignment(TextAlignment.CENTER);
        headerDiv.add(datePara);
        
        document.add(headerDiv);
    }
    
    private void addStatisticsCards(Document document, ProcessedData processedData, Integer totalMarks, PdfFont unicodeFont) {
        List<ProcessedResult> validResults = processedData.getValidResults();
        long fullMarksCount = validResults.stream()
                .filter(r -> r.getMarks().equals(totalMarks))
                .count();
        
        // Statistics container
        Table statsTable = new Table(UnitValue.createPercentArray(new float[]{1, 1, 1, 1}));
        statsTable.setWidth(UnitValue.createPercentValue(100))
            .setMarginBottom(12);
        
        // Total participants card
        Cell totalCard = createStatCard("Total Participants", String.valueOf(processedData.getTotalParticipants()), SECONDARY_BLUE, unicodeFont);
        statsTable.addCell(totalCard);
        
        // Valid results card
        Cell validCard = createStatCard("Valid Results", String.valueOf(validResults.size()), ACCENT_GREEN, unicodeFont);
        statsTable.addCell(validCard);
        
        // Full marks card
        Cell fullMarksCard = createStatCard("Full Marks", String.valueOf(fullMarksCount), ACCENT_ORANGE, unicodeFont);
        statsTable.addCell(fullMarksCard);
        
        // Average score card
        double avgScore = validResults.isEmpty() ? 0 : 
            validResults.stream().mapToInt(ProcessedResult::getMarks).average().orElse(0);
        Cell avgCard = createStatCard("Average Score", String.format("%.1f", avgScore), PRIMARY_BLUE, unicodeFont);
        statsTable.addCell(avgCard);
        
        document.add(statsTable);
    }
    
    private Cell createStatCard(String title, String value, Color bgColor, PdfFont unicodeFont) {
        Cell card = new Cell();
        card.setBorder(Border.NO_BORDER)
            .setBackgroundColor(GRAY_50)
            .setPadding(6)
            .setMargin(2)
            .setBorderRadius(new BorderRadius(5));
        
        // Value (large number)
        Paragraph valuePara = new Paragraph(value)
            .setFont(unicodeFont)
            .setFontSize(16)
            .setBold()
            .setFontColor(bgColor)
            .setTextAlignment(TextAlignment.CENTER)
            .setMarginBottom(4);
        
        // Title (small label)
        Paragraph titlePara = new Paragraph(title)
            .setFont(unicodeFont)
            .setFontSize(8)
            .setFontColor(GRAY_600)
            .setTextAlignment(TextAlignment.CENTER)
            .setMarginTop(0);
        
        card.add(valuePara);
        card.add(titlePara);
        
        return card;
    }
    
    private void addTop10Section(Document document, ProcessedData processedData, PdfFont unicodeFont) {
        // Section title with modern styling
        Paragraph sectionTitle = new Paragraph("Top 10 Performers")
            .setFont(unicodeFont)
            .setFontSize(16)
            .setBold()
            .setFontColor(GRAY_800)
            .setMarginBottom(10)
            .setTextAlignment(TextAlignment.LEFT);
        document.add(sectionTitle);
        
        // Modern table design
        List<ProcessedResult> top10 = processedData.getValidResults().stream()
                .limit(10)
                .collect(Collectors.toList());
        
           Table table = new Table(UnitValue.createPercentArray(new float[]{0.6f, 3.0f, 1.0f, 1.0f, 1.4f}));
           table.setWidth(UnitValue.createPercentValue(100))
               .setMarginBottom(6);
        
        // Modern header design
        table.addHeaderCell(createModernHeaderCell("Rank", unicodeFont));
        table.addHeaderCell(createModernHeaderCell("Name", unicodeFont));
        table.addHeaderCell(createModernHeaderCell("Marks", unicodeFont));
        table.addHeaderCell(createModernHeaderCell("Duration", unicodeFont));
        table.addHeaderCell(createModernHeaderCell("Performance", unicodeFont));
        
        // Data rows with alternating colors
        for (int i = 0; i < top10.size(); i++) {
            ProcessedResult result = top10.get(i);
            Color rowColor = i % 2 == 0 ? ColorConstants.WHITE : GRAY_50;
            
            // Rank with medal emoji for top 3
            String rankDisplay = getRankDisplay(result.getRank());
            table.addCell(createModernDataCell(rankDisplay, unicodeFont, rowColor, TextAlignment.CENTER));
            
            table.addCell(createModernDataCell(result.getName(), unicodeFont, rowColor, TextAlignment.LEFT));
            table.addCell(createModernDataCell(String.valueOf(result.getMarks()), unicodeFont, rowColor, TextAlignment.CENTER));
            table.addCell(createModernDataCell(result.getDuration(), unicodeFont, rowColor, TextAlignment.CENTER));
            
            // Performance indicator
            String performance = getPerformanceIndicator(result.getMarks(), processedData.getValidResults().get(0).getMarks());
            table.addCell(createModernDataCell(performance, unicodeFont, rowColor, TextAlignment.CENTER));
        }
        
        document.add(table);
    }
    
    private void generatePage2(Document document, ProcessedData processedData, Integer totalMarks, PdfFont unicodeFont) throws IOException {
        // Start Page 2
        document.add(new com.itextpdf.layout.element.AreaBreak());
        
        // Modern page header
        Div headerDiv = new Div();
        headerDiv.setBackgroundColor(ACCENT_GREEN)
                .setPadding(20)
                .setMarginBottom(25)
                .setBorderRadius(new BorderRadius(8));
        
        Paragraph title = new Paragraph("FULL MARKS ACHIEVERS")
                .setFont(unicodeFont)
                .setFontSize(22)
                .setBold()
                .setFontColor(ColorConstants.WHITE)
                .setTextAlignment(TextAlignment.CENTER);
        headerDiv.add(title);
        document.add(headerDiv);
        
        // Filter full marks recipients
        List<ProcessedResult> fullMarksResults = processedData.getValidResults().stream()
                .filter(r -> r.getMarks().equals(totalMarks))
                .collect(Collectors.toList());
        
        if (fullMarksResults.isEmpty()) {
            // Empty state with modern design
            Div emptyState = new Div();
            emptyState.setBackgroundColor(GRAY_50)
                     .setPadding(40)
                     .setTextAlignment(TextAlignment.CENTER)
                     .setBorderRadius(new BorderRadius(8));
            
            Paragraph emptyText = new Paragraph("\n\nNo Perfect Scores\n\nNo participants achieved full marks in this quiz.")
                    .setFont(unicodeFont)
                    .setFontSize(16)
                    .setFontColor(GRAY_600)
                    .setTextAlignment(TextAlignment.CENTER);
            emptyState.add(emptyText);
            document.add(emptyState);
        } else {
            // Excellence summary card
            Div summaryCard = new Div();
            summaryCard.setBackgroundColor(LIGHT_BLUE)
                      .setPadding(20)
                      .setMarginBottom(20)
                      .setBorderRadius(new BorderRadius(6))
                      .setBorder(new SolidBorder(SECONDARY_BLUE, 2));
            
            Paragraph summary = new Paragraph(String.format("Congratulations! %d participant(s) achieved perfect scores!", fullMarksResults.size()))
                    .setFont(unicodeFont)
                    .setFontSize(14)
                    .setBold()
                    .setFontColor(PRIMARY_BLUE)
                    .setTextAlignment(TextAlignment.CENTER);
            summaryCard.add(summary);
            document.add(summaryCard);
            
            // Modern achievers table
            Table table = new Table(UnitValue.createPercentArray(new float[]{0.8f, 3.5f, 1.2f, 1.5f}));
            table.setWidth(UnitValue.createPercentValue(100));
            
            // Header
            table.addHeaderCell(createModernHeaderCell("Rank", unicodeFont));
            table.addHeaderCell(createModernHeaderCell("Name", unicodeFont));
            table.addHeaderCell(createModernHeaderCell("Marks", unicodeFont));
            table.addHeaderCell(createModernHeaderCell("Duration", unicodeFont));
            
            // Data with celebration styling
            for (int i = 0; i < fullMarksResults.size(); i++) {
                ProcessedResult result = fullMarksResults.get(i);
                Color rowColor = i % 2 == 0 ? new DeviceRgb(255, 251, 235) : new DeviceRgb(254, 249, 195); // Gold tints
                
                String rankDisplay = getRankDisplay(result.getRank());
                table.addCell(createModernDataCell(rankDisplay, unicodeFont, rowColor, TextAlignment.CENTER));
                table.addCell(createModernDataCell(result.getName(), unicodeFont, rowColor, TextAlignment.LEFT));
                table.addCell(createModernDataCell(String.valueOf(result.getMarks()), unicodeFont, rowColor, TextAlignment.CENTER));
                table.addCell(createModernDataCell(result.getDuration(), unicodeFont, rowColor, TextAlignment.CENTER));
            }
            
            document.add(table);
        }
        
        // Modern Pie Chart after Full Marks list
        addModernChart(document, processedData.getValidResults(), totalMarks);
        
        document.add(new com.itextpdf.layout.element.AreaBreak());
    }
    
    private void generatePage3(Document document, ProcessedData processedData, Integer totalMarks, PdfFont unicodeFont) {
        // Modern page header
        Div headerDiv = new Div();
        headerDiv.setBackgroundColor(ACCENT_RED)
                .setPadding(20)
                .setMarginBottom(25)
                .setBorderRadius(new BorderRadius(8));
        
        Paragraph title = new Paragraph("DATA ANALYSIS & ANOMALIES")
                .setFont(unicodeFont)
                .setFontSize(22)
                .setBold()
                .setFontColor(ColorConstants.WHITE)
                .setTextAlignment(TextAlignment.CENTER);
        headerDiv.add(title);
        document.add(headerDiv);
        
        // Section 1: Fast Attempted Results
        addAnomalySection(document, unicodeFont,
            "Rapid Completion Alerts",
            String.format("Participants who completed the quiz in under %d seconds (<%d×5)", totalMarks * 5, totalMarks),
            processedData.getFastAttemptedResults(),
            ACCENT_ORANGE);
        
        // Section 2: Duplicate Attempts
        addDuplicateSection(document, unicodeFont, processedData.getDuplicateNames());
        
        // Section 3: Invalid Data
        addInvalidDataSection(document, unicodeFont, processedData.getNullMarksDurationNames());
    }
    
    private void addAnomalySection(Document document, PdfFont unicodeFont, String title, String description, List<ProcessedResult> results, Color accentColor) {
        // Section header
        Div sectionHeader = new Div();
        sectionHeader.setBackgroundColor(new DeviceRgb(255, 248, 240)) // Light orange background
                    .setPadding(15)
                    .setMarginTop(20)
                    .setMarginBottom(10)
                    .setBorderRadius(new BorderRadius(6))
                    .setBorder(new SolidBorder(accentColor, 1));
        
        Paragraph sectionTitle = new Paragraph(title)
                .setFont(unicodeFont)
                .setFontSize(16)
                .setBold()
                .setFontColor(accentColor);
        
        Paragraph sectionDesc = new Paragraph(description)
                .setFont(unicodeFont)
                .setFontSize(11)
                .setFontColor(GRAY_600)
                .setMarginTop(5);
        
        sectionHeader.add(sectionTitle);
        sectionHeader.add(sectionDesc);
        document.add(sectionHeader);
        
        if (results.isEmpty()) {
            Paragraph none = new Paragraph("No issues found")
                    .setFont(unicodeFont)
                    .setFontColor(ACCENT_GREEN)
                    .setMarginLeft(20)
                    .setMarginBottom(20)
                    .setItalic();
            document.add(none);
        } else {
            Table table = new Table(UnitValue.createPercentArray(new float[]{3, 1.5f, 1.5f}));
            table.setWidth(UnitValue.createPercentValue(100))
                 .setMarginBottom(20);
            
            // Header with warning color
            table.addHeaderCell(new Cell()
                .add(new Paragraph("Name").setBold().setFont(unicodeFont).setFontColor(ColorConstants.WHITE))
                .setBackgroundColor(accentColor)
                .setPadding(10)
                .setBorder(Border.NO_BORDER));
            table.addHeaderCell(new Cell()
                .add(new Paragraph("Marks").setBold().setFont(unicodeFont).setFontColor(ColorConstants.WHITE))
                .setBackgroundColor(accentColor)
                .setPadding(10)
                .setBorder(Border.NO_BORDER));
            table.addHeaderCell(new Cell()
                .add(new Paragraph("Duration").setBold().setFont(unicodeFont).setFontColor(ColorConstants.WHITE))
                .setBackgroundColor(accentColor)
                .setPadding(10)
                .setBorder(Border.NO_BORDER));
            
            for (int i = 0; i < results.size(); i++) {
                ProcessedResult result = results.get(i);
                Color rowColor = i % 2 == 0 ? ColorConstants.WHITE : new DeviceRgb(254, 242, 242); // Light red tint
                
                table.addCell(createModernDataCell(result.getName(), unicodeFont, rowColor, TextAlignment.LEFT));
                table.addCell(createModernDataCell(String.valueOf(result.getMarks()), unicodeFont, rowColor, TextAlignment.CENTER));
                table.addCell(createModernDataCell(result.getDuration(), unicodeFont, rowColor, TextAlignment.CENTER));
            }
            
            document.add(table);
        }
    }
    
    private void addDuplicateSection(Document document, PdfFont unicodeFont, List<String> duplicateNames) {
        // Section header
        Div sectionHeader = new Div();
        sectionHeader.setBackgroundColor(new DeviceRgb(255, 247, 237)) // Light amber
                    .setPadding(15)
                    .setMarginTop(20)
                    .setMarginBottom(10)
                    .setBorderRadius(new BorderRadius(6))
                    .setBorder(new SolidBorder(ACCENT_ORANGE, 1));
        
        Paragraph sectionTitle = new Paragraph("Multiple Attempt Detection")
                .setFont(unicodeFont)
                .setFontSize(16)
                .setBold()
                .setFontColor(ACCENT_ORANGE);
        
        Paragraph sectionDesc = new Paragraph("Participants who attempted the quiz multiple times (only first attempt counted)")
                .setFont(unicodeFont)
                .setFontSize(11)
                .setFontColor(GRAY_600)
                .setMarginTop(5);
        
        sectionHeader.add(sectionTitle);
        sectionHeader.add(sectionDesc);
        document.add(sectionHeader);
        
        if (duplicateNames.isEmpty()) {
            Paragraph none = new Paragraph("No duplicate attempts detected")
                    .setFont(unicodeFont)
                    .setFontColor(ACCENT_GREEN)
                    .setMarginLeft(20)
                    .setMarginBottom(20)
                    .setItalic();
            document.add(none);
        } else {
            Div namesList = new Div();
            namesList.setBackgroundColor(new DeviceRgb(255, 251, 235))
                    .setPadding(15)
                    .setBorderRadius(new BorderRadius(4))
                    .setMarginBottom(20);
            
            StringBuilder duplicates = new StringBuilder();
            for (int i = 0; i < duplicateNames.size(); i++) {
                duplicates.append("• ").append(duplicateNames.get(i));
                if (i < duplicateNames.size() - 1) duplicates.append("\n");
            }
            
            Paragraph namesPara = new Paragraph(duplicates.toString())
                    .setFont(unicodeFont)
                    .setFontSize(12)
                    .setFontColor(GRAY_800);
            namesList.add(namesPara);
            document.add(namesList);
        }
    }
    
    private void addInvalidDataSection(Document document, PdfFont unicodeFont, List<String> invalidNames) {
        // Section header
        Div sectionHeader = new Div();
        sectionHeader.setBackgroundColor(new DeviceRgb(254, 242, 242)) // Light red
                    .setPadding(15)
                    .setMarginTop(20)
                    .setMarginBottom(10)
                    .setBorderRadius(new BorderRadius(6))
                    .setBorder(new SolidBorder(ACCENT_RED, 1));
        
        Paragraph sectionTitle = new Paragraph("Data Integrity Issues")
                .setFont(unicodeFont)
                .setFontSize(16)
                .setBold()
                .setFontColor(ACCENT_RED);
        
        Paragraph sectionDesc = new Paragraph("Participants with invalid or incomplete data (missing scores/duration)")
                .setFont(unicodeFont)
                .setFontSize(11)
                .setFontColor(GRAY_600)
                .setMarginTop(5);
        
        sectionHeader.add(sectionTitle);
        sectionHeader.add(sectionDesc);
        document.add(sectionHeader);
        
        if (invalidNames.isEmpty()) {
            Paragraph none = new Paragraph("All data is valid and complete")
                    .setFont(unicodeFont)
                    .setFontColor(ACCENT_GREEN)
                    .setMarginLeft(20)
                    .setMarginBottom(20)
                    .setItalic();
            document.add(none);
        } else {
            Div namesList = new Div();
            namesList.setBackgroundColor(new DeviceRgb(254, 226, 226))
                    .setPadding(15)
                    .setBorderRadius(new BorderRadius(4))
                    .setMarginBottom(20);
            
            StringBuilder invalidData = new StringBuilder();
            for (int i = 0; i < invalidNames.size(); i++) {
                invalidData.append("• ").append(invalidNames.get(i));
                if (i < invalidNames.size() - 1) invalidData.append("\n");
            }
            
            Paragraph namesPara = new Paragraph(invalidData.toString())
                    .setFont(unicodeFont)
                    .setFontSize(12)
                    .setFontColor(GRAY_800);
            namesList.add(namesPara);
            document.add(namesList);
        }
    }
    
    private String getRankDisplay(int rank) {
        switch (rank) {
            case 1: return "1";
            case 2: return "2";
            case 3: return "3";
            default: return String.valueOf(rank);
        }
    }
    
    private String getPerformanceIndicator(int marks, int topMarks) {
        double percentage = (marks * 100.0) / topMarks;
        if (percentage >= 90) return "Excellent";
        if (percentage >= 80) return "Very Good";
        if (percentage >= 70) return "Good";
        if (percentage >= 60) return "Average";
        return "Below Avg";
    }
    
    private Cell createModernHeaderCell(String text, PdfFont unicodeFont) {
        return new Cell()
                .add(new Paragraph(text).setBold().setFont(unicodeFont).setFontSize(10).setFontColor(ColorConstants.WHITE))
                .setBackgroundColor(PRIMARY_BLUE)
                .setTextAlignment(TextAlignment.CENTER)
                .setPadding(6)
                .setBorder(Border.NO_BORDER);
    }
    
    private Cell createModernDataCell(String text, PdfFont unicodeFont, Color bgColor, TextAlignment alignment) {
        return new Cell()
                .add(new Paragraph(text).setFont(unicodeFont).setFontSize(9).setFontColor(GRAY_800))
                .setBackgroundColor(bgColor)
                .setTextAlignment(alignment)
                .setPadding(6)
                .setBorder(Border.NO_BORDER);
    }
    
    private void addModernChart(Document document, List<ProcessedResult> validResults, Integer totalMarks) {
        // Chart section title
        Paragraph chartTitle = new Paragraph("Score Distribution Analysis")
                .setFont(createUnicodeFont())
                .setFontSize(20)
                .setBold()
                .setFontColor(GRAY_800)
                .setMarginBottom(15)
                .setTextAlignment(TextAlignment.LEFT);
        document.add(chartTitle);
        
        try {
            byte[] chartImage = generateModernPieChart(validResults, totalMarks);
            com.itextpdf.layout.element.Image pdfImage = 
                new com.itextpdf.layout.element.Image(
                    com.itextpdf.io.image.ImageDataFactory.create(chartImage));
            pdfImage.setWidth(400);
            pdfImage.setMarginTop(10);
            pdfImage.setHorizontalAlignment(com.itextpdf.layout.properties.HorizontalAlignment.CENTER);
            document.add(pdfImage);
        } catch (Exception e) {
            logger.error("Error generating modern chart", e);
            document.add(new Paragraph("Chart generation failed").setMarginTop(10));
        }
    }
    
    private byte[] generateModernPieChart(List<ProcessedResult> results, Integer totalMarks) throws IOException {
        // Create dataset for marks distribution with better grouping
        Map<String, Long> distribution = new HashMap<>();
        
        // Group scores into ranges for better visualization
        for (ProcessedResult result : results) {
            String range = getScoreRange(result.getMarks(), totalMarks);
            distribution.merge(range, 1L, Long::sum);
        }
        
        DefaultPieDataset<String> dataset = new DefaultPieDataset<>();
        for (Map.Entry<String, Long> entry : distribution.entrySet()) {
            if (entry.getValue() > 0) {
                double percentage = (entry.getValue() * 100.0) / results.size();
                dataset.setValue(entry.getKey() + " (" + String.format("%.1f", percentage) + "%)", 
                        entry.getValue());
            }
        }
        
        JFreeChart chart = ChartFactory.createPieChart(
                "Score Distribution by Performance Levels",
                dataset,
                true,
                true,
                false
        );
        
        // Modern chart styling
        chart.setBackgroundPaint(java.awt.Color.WHITE);
        chart.getTitle().setFont(new java.awt.Font("Arial", java.awt.Font.BOLD, 16));
        chart.getTitle().setPaint(new java.awt.Color(31, 41, 55)); // GRAY_800
        
        org.jfree.chart.plot.PiePlot plot = (org.jfree.chart.plot.PiePlot) chart.getPlot();
        plot.setBackgroundPaint(java.awt.Color.WHITE);
        plot.setOutlineVisible(false);
        plot.setShadowPaint(null);
        plot.setLabelFont(new java.awt.Font("Arial", java.awt.Font.PLAIN, 11));
        
        // Modern color palette
        java.awt.Color[] modernColors = {
            new java.awt.Color(37, 99, 235),   // PRIMARY_BLUE
            new java.awt.Color(34, 197, 94),   // ACCENT_GREEN
            new java.awt.Color(249, 115, 22),  // ACCENT_ORANGE
            new java.awt.Color(239, 68, 68),   // ACCENT_RED
            new java.awt.Color(168, 85, 247),  // Purple
            new java.awt.Color(6, 182, 212)    // Cyan
        };
        
        int colorIndex = 0;
        for (Object key : dataset.getKeys()) {
            plot.setSectionPaint((String) key, modernColors[colorIndex % modernColors.length]);
            colorIndex++;
        }
        
        BufferedImage bufferedImage = chart.createBufferedImage(500, 350);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(bufferedImage, "png", baos);
        return baos.toByteArray();
    }
    
    private String getScoreRange(int marks, int totalMarks) {
        double percentage = (marks * 100.0) / totalMarks;
        if (percentage == 100) return "Perfect (100%)";
        if (percentage >= 90) return "Excellent (90-99%)";
        if (percentage >= 80) return "Very Good (80-89%)";
        if (percentage >= 70) return "Good (70-79%)";
        if (percentage >= 60) return "Average (60-69%)";
        if (percentage >= 50) return "Below Average (50-59%)";
        return "Needs Improvement (<50%)";
    }
}
