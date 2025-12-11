package com.givegita.quizreport.model;

import java.util.ArrayList;
import java.util.List;

public class ProcessedData {
    private List<ProcessedResult> validResults = new ArrayList<>();
    private List<ProcessedResult> fastAttemptedResults = new ArrayList<>();
    private List<String> duplicateNames = new ArrayList<>();
    private List<String> nullMarksDurationNames = new ArrayList<>();

    public List<ProcessedResult> getValidResults() { return validResults; }
    public void setValidResults(List<ProcessedResult> validResults) { this.validResults = validResults; }

    public List<ProcessedResult> getFastAttemptedResults() { return fastAttemptedResults; }
    public void setFastAttemptedResults(List<ProcessedResult> fastAttemptedResults) { this.fastAttemptedResults = fastAttemptedResults; }

    public List<String> getDuplicateNames() { return duplicateNames; }
    public void setDuplicateNames(List<String> duplicateNames) { this.duplicateNames = duplicateNames; }

    public List<String> getNullMarksDurationNames() { return nullMarksDurationNames; }
    public void setNullMarksDurationNames(List<String> nullMarksDurationNames) { this.nullMarksDurationNames = nullMarksDurationNames; }
    
    /**
     * Calculate total participants including all categories
     * Formula: ValidResult + FastAttemptedResults + DuplicateNames(Count one time only) + NullMarksDurationNames
     */
    public int getTotalParticipants() {
        return validResults.size() + fastAttemptedResults.size() + duplicateNames.size() + nullMarksDurationNames.size();
    }
}
