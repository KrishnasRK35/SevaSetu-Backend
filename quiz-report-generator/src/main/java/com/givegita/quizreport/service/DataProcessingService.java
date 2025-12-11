package com.givegita.quizreport.service;

import com.givegita.quizreport.model.ProcessedData;
import com.givegita.quizreport.model.ProcessedResult;
import com.givegita.quizreport.model.QuizResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class DataProcessingService {
    
    private static final Logger logger = LoggerFactory.getLogger(DataProcessingService.class);
    
    @Value("${admin.mobile.numbers:}")
    private String adminMobileNumbers;
    
    /**
     * Processes raw quiz results according to business rules
     * @param rawResults Raw quiz results from API
     * @param totalMarks Total marks for the quiz (entered by user)
     * @param nameToReject Comma-separated names to reject from results (can be null)
     * @return Processed data with categorized results
     */
    public ProcessedData processQuizResults(List<QuizResult> rawResults, Integer totalMarks, 
                                          String nameToReject) {
        logger.info("Processing {} quiz results", rawResults.size());
        
        // Get admin mobiles from properties
        List<String> adminMobiles = getAdminMobilesFromProperties();
        logger.info("Admin mobiles from properties: {}", adminMobiles);
        
        ProcessedData processedData = new ProcessedData();
        
        // Step 1: Filter out admin attempts and invalid names
        List<QuizResult> filteredResults = new ArrayList<>();
        
        for (QuizResult result : rawResults) {
            // Skip if name is null or empty
            if (result.getName() == null || result.getName().trim().isEmpty()) {
                logger.debug("Skipping result with null/empty name");
                continue;
            }
            
            // Validate name - reject if contains numbers
            String cleanName = result.getName().trim();
            if (!isValidName(cleanName)) {
                logger.debug("Skipping result with invalid name (contains numbers): {}", cleanName);
                continue;
            }
            
            // Filter out rejected names
            if (isRejectedName(result, nameToReject, adminMobiles)) {
                logger.debug("Filtering out rejected name: {} ({})", result.getName(), result.getMobile());
                continue;
            }
            
            filteredResults.add(result);
        }
        
        logger.info("After filtering rejected names and invalid names: {} results", filteredResults.size());
        // Step 2: Handle duplicates - keep only the first attempt (earliest quizDate)
        // Use name normalization for better duplicate detection
        Map<String, QuizResult> uniqueResults = new HashMap<>();
        Set<String> duplicates = new HashSet<>();
        
        for (QuizResult result : filteredResults) {
            // Normalize name for duplicate detection (lowercase, remove extra spaces)
            String normalizedName = normalizeName(result.getName());
            
            if (uniqueResults.containsKey(normalizedName)) {
                duplicates.add(result.getName());
                QuizResult existing = uniqueResults.get(normalizedName);
                // Keep the earlier attempt
                if (result.getQuizDate().isBefore(existing.getQuizDate())) {
                    uniqueResults.put(normalizedName, result);
                }
            } else {
                uniqueResults.put(normalizedName, result);
            }
        }
        
        processedData.getDuplicateNames().addAll(duplicates);
        logger.info("Found {} duplicate attempts", duplicates.size());
        
        // Step 3: Process valid results
        int minimumDuration = totalMarks * 5; // seconds
        
        for (QuizResult result : uniqueResults.values()) {
            // Check for null/invalid data
            if (result.getMarks() == null || result.getDuration() == null || result.getDurationInSecond() == null) {
                logger.warn("Adding to null marks/duration list: {} - marks: {}, duration: {}", 
                           result.getName(), result.getMarks(), result.getDuration());
                processedData.getNullMarksDurationNames().add(result.getName());
                continue;
            }
            
            // Convert marks
            int convertedMarks = (int) Math.round((result.getMarks() / 100.0) * totalMarks);
            
            ProcessedResult processed = new ProcessedResult();
            processed.setName(result.getName());
            processed.setMarks(convertedMarks);
            processed.setDuration(result.getDuration());
            processed.setMobile(result.getMobile());
            
            // Check if quiz was taken too quickly (fast attempt)
            if (result.getDurationInSecond() < minimumDuration) {
                processedData.getFastAttemptedResults().add(processed);
            } else {
                processedData.getValidResults().add(processed);
            }
        }
        
        // Step 4: Sort valid results - first by marks (descending), then by duration (ascending)
        processedData.getValidResults().sort((r1, r2) -> {
            int marksCompare = r2.getMarks().compareTo(r1.getMarks());
            if (marksCompare != 0) {
                return marksCompare;
            }
            // Parse duration for comparison
            return compareDuration(r1.getDuration(), r2.getDuration());
        });
        
        // Step 5: Assign ranks
        for (int i = 0; i < processedData.getValidResults().size(); i++) {
            processedData.getValidResults().get(i).setRank(i + 1);
        }
        
        logger.info("Processing complete - Valid: {}, Fast Attempted: {}, Null Marks/Duration: {}, Duplicates: {}", 
                processedData.getValidResults().size(),
                processedData.getFastAttemptedResults().size(),
                processedData.getNullMarksDurationNames().size(),
                processedData.getDuplicateNames().size());
        
        logger.info("Total Participants: {}", processedData.getTotalParticipants());
        
        return processedData;
    }
    
    /**
     * Normalizes name for duplicate detection
     * Converts to lowercase, removes extra spaces, and trims
     */
    private String normalizeName(String name) {
        if (name == null) {
            return "";
        }
        // Convert to lowercase, replace multiple spaces with single space, and trim
        return name.toLowerCase().replaceAll("\\s+", " ").trim();
    }
    
    /**
     * Validates if a name is acceptable (no numbers allowed, but Hindi characters are allowed)
     */
    private boolean isValidName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return false;
        }
        // Check if name contains any digits (but allow Hindi/Devanagari characters)
        // Hindi characters range: \u0900-\u097F
        // Allow alphabets (both English and Hindi), spaces, dots, apostrophes
        return name.matches("[a-zA-Z\u0900-\u097F\s.']+");
    }
    
    /**
     * Checks if this participant should be rejected based on name or mobile
     */
    private boolean isRejectedName(QuizResult result, String nameToReject, List<String> adminMobiles) {
        // Check against backend admin mobile numbers list
        if (adminMobiles != null && !adminMobiles.isEmpty() && result.getMobile() != null) {
            if (adminMobiles.contains(result.getMobile())) {
                return true;
            }
        }
        
        // Check against UI provided names to reject (comma-separated)
        if (nameToReject != null && !nameToReject.trim().isEmpty()) {
            // Split by comma and check each name
            String[] namesToReject = nameToReject.split(",");
            
            for (String nameEntry : namesToReject) {
                String trimmedName = nameEntry.trim();
                if (trimmedName.isEmpty()) {
                    continue;
                }
                
                // Check if it's a mobile number match
                if (trimmedName.equals(result.getMobile())) {
                    return true;
                }
                
                // Check if it's a name match (case insensitive)
                if (result.getName() != null && 
                    result.getName().trim().equalsIgnoreCase(trimmedName)) {
                    return true;
                }
            }
        }
        
        return false;
    }
    
    /**
     * Gets admin mobile numbers from application.properties
     */
    private List<String> getAdminMobilesFromProperties() {
        if (adminMobileNumbers == null || adminMobileNumbers.trim().isEmpty()) {
            return new ArrayList<>();
        }
        
        return Arrays.stream(adminMobileNumbers.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }
    
    /**
     * Compares two duration strings (e.g., "6m 23s", "1m 39s")
     * Returns negative if d1 < d2, positive if d1 > d2, 0 if equal
     */
    private int compareDuration(String d1, String d2) {
        int seconds1 = parseDurationToSeconds(d1);
        int seconds2 = parseDurationToSeconds(d2);
        return Integer.compare(seconds1, seconds2);
    }
    
    /**
     * Parses duration string to seconds
     * Format: "6m 23s" or "1m 39s"
     */
    private int parseDurationToSeconds(String duration) {
        if (duration == null || duration.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        
        int totalSeconds = 0;
        String[] parts = duration.split(" ");
        
        for (String part : parts) {
            if (part.endsWith("m")) {
                totalSeconds += Integer.parseInt(part.replace("m", "")) * 60;
            } else if (part.endsWith("s")) {
                totalSeconds += Integer.parseInt(part.replace("s", ""));
            }
        }
        
        return totalSeconds;
    }
    
    /**
     * Gets statistics for the processed data
     */
    public Map<String, Object> getStatistics(ProcessedData processedData, Integer totalMarks) {
        Map<String, Object> stats = new HashMap<>();
        
        List<ProcessedResult> validResults = processedData.getValidResults();
        
        // Use the new total participants calculation
        stats.put("totalParticipants", processedData.getTotalParticipants());
        
        // Count participants with full marks
        long fullMarksCount = validResults.stream()
                .filter(r -> r.getMarks().equals(totalMarks))
                .count();
        stats.put("fullMarksCount", fullMarksCount);
        
        // Distribution by marks range (only for valid results)
        Map<String, Long> distribution = new HashMap<>();
        for (int i = 0; i <= totalMarks; i++) {
            final int marks = i;
            long count = validResults.stream()
                    .filter(r -> r.getMarks().equals(marks))
                    .count();
            if (count > 0) {
                distribution.put(String.valueOf(marks), count);
            }
        }
        stats.put("marksDistribution", distribution);
        
        return stats;
    }
}
