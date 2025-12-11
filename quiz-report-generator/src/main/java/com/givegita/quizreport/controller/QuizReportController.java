package com.givegita.quizreport.controller;

import com.givegita.quizreport.dto.QuizReportRequest;
import com.givegita.quizreport.service.ReportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import java.util.HashMap;
import java.util.Map;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@RestController
@RequestMapping("/api/quiz-reports")
@CrossOrigin(origins = "*")
public class QuizReportController {
    
    private static final Logger logger = LoggerFactory.getLogger(QuizReportController.class);
    
    private final ReportService reportService;
    
    public QuizReportController(ReportService reportService) {
        this.reportService = reportService;
    }
    
    /**
     * Generates and downloads quiz reports (Excel + PDF) as a ZIP file
     * @param request Quiz report request containing quizCode, totalMarks, and adminMobile
     * @return ZIP file containing both Excel and PDF reports
     */
    @PostMapping("/generate")
    public ResponseEntity<?> generateQuizReport(@Valid @RequestBody QuizReportRequest request) {
        logger.info("Received request: quizCode={}, totalMarks={}, nameToReject={}, quizName={}, quizDate={}", 
                request.getQuizCode(), request.getTotalMarks(), request.getNameToReject(),
                request.getQuizName(), request.getQuizDate());
        
        try {
            // Additional business logic validation can be added here if needed
            // Basic validation is now handled by @Valid annotation
            
            // Generate reports
            File[] reports = reportService.generateReports(
                    request.getQuizCode(),
                    request.getTotalMarks(),
                    request.getNameToReject(),
                    request.getQuizName(),
                    request.getQuizDate()
            );
            
            File excelFile = reports[0];
            File pdfFile = reports[1];
            
            // Create ZIP file containing both reports
            File zipFile = createZipFile(excelFile, pdfFile, request.getQuizCode());
            
            // Prepare response
            Resource resource = new FileSystemResource(zipFile);
            
            HttpHeaders headers = new HttpHeaders();
            headers.add(HttpHeaders.CONTENT_DISPOSITION, 
                    "attachment; filename=" + request.getQuizCode() + "_reports.zip");
            headers.add(HttpHeaders.CONTENT_TYPE, "application/zip");
            
            logger.info("Successfully generated and returning report ZIP file");
            
            return ResponseEntity.ok()
                    .headers(headers)
                    .contentLength(zipFile.length())
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(resource);
            
        } catch (Exception e) {
            logger.error("Error generating quiz report: {}", e.getMessage(), e);
            
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Report generation failed");
            errorResponse.put("message", "An error occurred while generating the quiz report");
            errorResponse.put("details", e.getMessage());
            
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }
    
    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        logger.info("Health check called");
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "Quiz Report Service is running on port 8081");
        response.put("status", "UP");
        response.put("timestamp", java.time.LocalDateTime.now().toString());
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Test endpoint for JSON parsing
     */
    @PostMapping("/test")
    public ResponseEntity<Map<String, Object>> test(@Valid @RequestBody QuizReportRequest request) {
        logger.info("TEST endpoint - Received quizCode: {}, totalMarks: {}, nameToReject: {}, quizName: {}, quizDate: {}", 
                request.getQuizCode(), request.getTotalMarks(), request.getNameToReject(),
                request.getQuizName(), request.getQuizDate());
        
        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "TEST SUCCESS - Data received correctly");
        response.put("receivedData", request);
        
        return ResponseEntity.ok(response);
    }
    
    /**
     * Creates a ZIP file containing Excel and PDF reports
     */
    private File createZipFile(File excelFile, File pdfFile, String quizCode) throws IOException {
        File zipFile = new File(excelFile.getParent(), quizCode + "_reports.zip");
        
        try (ZipOutputStream zos = new ZipOutputStream(new java.io.FileOutputStream(zipFile))) {
            // Add Excel file
            addToZip(excelFile, zos);
            
            // Add PDF file
            addToZip(pdfFile, zos);
        }
        
        return zipFile;
    }
    
    private void addToZip(File file, ZipOutputStream zos) throws IOException {
        ZipEntry zipEntry = new ZipEntry(file.getName());
        zos.putNextEntry(zipEntry);
        
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buffer = new byte[1024];
            int length;
            while ((length = fis.read(buffer)) > 0) {
                zos.write(buffer, 0, length);
            }
        }
        
        zos.closeEntry();
    }
}
