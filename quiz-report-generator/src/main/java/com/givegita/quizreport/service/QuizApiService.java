package com.givegita.quizreport.service;

import com.givegita.quizreport.model.QuizApiResponse;
import com.givegita.quizreport.model.QuizResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Service
public class QuizApiService {
    
    private static final Logger logger = LoggerFactory.getLogger(QuizApiService.class);
    
    private final RestTemplate restTemplate;
    
    @Value("${quiz.service.base-url}")
    private String baseUrl;
    
    public QuizApiService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }
    
    /**
     * Fetches quiz results from the external API
     * @param quizCode The quiz code (e.g., "sb-1.2.6-7")
     * @return List of quiz results
     */
    public List<QuizResult> fetchQuizResults(String quizCode) {
        try {
            String url = baseUrl + "/quiz-result/" + quizCode;
            logger.info("Fetching quiz results from: {}", url);
            
            QuizApiResponse response = restTemplate.getForObject(url, QuizApiResponse.class);
            
            if (response == null) {
                logger.error("Received null response from API");
                throw new RuntimeException("API returned null response");
            }
            
            if (response.getData() == null || response.getData().isEmpty()) {
                logger.warn("No data found for quiz code: {}", quizCode);
                throw new RuntimeException("No quiz results found for code: " + quizCode);
            }
            
            logger.info("Successfully fetched {} quiz results", response.getData().size());
            return response.getData();
            
        } catch (Exception e) {
            logger.error("Error fetching quiz results for code: {} - {}", quizCode, e.getMessage(), e);
            throw new RuntimeException("Failed to fetch quiz results: " + e.getMessage(), e);
        }
    }
}
