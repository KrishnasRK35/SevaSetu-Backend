package com.givegita.quizreport.service;

import com.givegita.quizreport.model.ProcessedData;
import com.givegita.quizreport.model.QuizResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class ReportService {
    
    private static final Logger logger = LoggerFactory.getLogger(ReportService.class);
    
    private final QuizApiService quizApiService;
    private final DataProcessingService dataProcessingService;
    private final ExcelGenerationService excelGenerationService;
    private final ApplicationContext applicationContext;
    
    @Value("${report.temp.directory}")
    private String tempDirectory;
    
    public ReportService(QuizApiService quizApiService,
                         DataProcessingService dataProcessingService,
                         ExcelGenerationService excelGenerationService,
                         ApplicationContext applicationContext) {
        this.quizApiService = quizApiService;
        this.dataProcessingService = dataProcessingService;
        this.excelGenerationService = excelGenerationService;
        this.applicationContext = applicationContext;
    }
    
    /**
     * Generates both Excel and PDF reports for a quiz
     * @param quizCode Quiz code to fetch results for
     * @param totalMarks Total marks for the quiz
     * @param nameToReject Comma-separated names to reject from results (can be null)
     * @param quizName Name of the quiz (optional)
     * @param quizDate Date of the quiz (optional)
     * @return Array of File objects [excelFile, pdfFile]
     */
    public File[] generateReports(String quizCode, Integer totalMarks, String nameToReject, 
                                   String quizName, String quizDate) throws IOException {
        logger.info("Starting report generation for quiz: {}", quizCode);
        
        try {
            // Step 1: Fetch quiz results from API
            logger.info("Step 1: Fetching quiz results from API...");
            List<QuizResult> rawResults = quizApiService.fetchQuizResults(quizCode);
            logger.info("Step 1 SUCCESS: Fetched {} results", rawResults.size());
            
            if (rawResults.isEmpty()) {
                throw new RuntimeException("No quiz results found for code: " + quizCode);
            }
            
            // Step 2: Process the data
            logger.info("Step 2: Processing quiz data...");
            ProcessedData processedData = dataProcessingService.processQuizResults(rawResults, totalMarks, nameToReject);
            logger.info("Step 2 SUCCESS: Processed {} valid results", processedData.getValidResults().size());
            
            // Step 3: Create output directory
            logger.info("Step 3: Creating output directory...");
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String outputDir = tempDirectory + File.separator + quizCode + "_" + timestamp;
            logger.info("Output directory: {}", outputDir);
            Files.createDirectories(Paths.get(outputDir));
            logger.info("Step 3 SUCCESS: Output directory created");
            
            // Step 4: Generate Excel report
            logger.info("Step 4: Generating Excel report...");
            String excelPath = outputDir + File.separator + quizCode + "_results.xlsx";
            File excelFile = excelGenerationService.generateExcelReport(processedData, totalMarks, quizName, quizDate, excelPath);
            logger.info("Step 4 SUCCESS: Excel file created at {}", excelFile.getAbsolutePath());
            
            // Step 5: Generate PDF report
            logger.info("Step 5: Generating PDF report...");
            String pdfPath = outputDir + File.separator + quizCode + "_report.pdf";
            
            // Get a fresh instance of PdfGenerationService to avoid any state sharing
            PdfGenerationService pdfGenerationService = applicationContext.getBean(PdfGenerationService.class);
            File pdfFile = pdfGenerationService.generatePdfReport(processedData, totalMarks, quizName, quizDate, pdfPath);
            logger.info("Step 5 SUCCESS: PDF file created at {}", pdfFile.getAbsolutePath());
            
            logger.info("Report generation completed successfully");
            
            return new File[]{excelFile, pdfFile};
            
        } catch (Exception e) {
            logger.error("ERROR in report generation: {}", e.getMessage(), e);
            throw new IOException("Failed to generate reports: " + e.getMessage(), e);
        }
    }
}
