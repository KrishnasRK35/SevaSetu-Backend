# Quiz Report Generator

A Spring Boot application for processing quiz results and generating comprehensive reports in Excel and PDF formats.

## Features

- **API Integration**: Fetches quiz results from external API
- **Data Processing**: 
  - Filters duplicates (keeps first attempt based on quiz date)
  - Removes admin attempts
  - Validates quiz duration
  - Converts and scales marks
  - Sorts by marks and duration
- **Report Generation**:
  - **Excel Report**: Complete results with Rank, Name, Marks, Duration, and Remarks columns
  - **PDF Report** (3 pages):
    - Page 1: Top 10 participants, statistics, and marks distribution pie chart
    - Page 2: All participants with full marks
    - Page 3: Anomalies (suspicious fast completions, duplicates, invalid durations)
- **Download**: Returns both reports in a ZIP file

## Requirements

- Java 17 or higher
- Maven 3.6+
- Internet connection (to fetch quiz results from API)

## Installation

1. Clone or extract the project
2. Navigate to project directory:
   ```bash
   cd quiz-report-generator
   ```

3. Build the project:
   ```bash
   mvn clean install
   ```

4. Run the application:
   ```bash
   mvn spring-boot:run
   ```

The application will start on `http://localhost:8081`

## Error Handling

This application implements comprehensive error handling for invalid user inputs and system errors. All errors are returned in a standardized JSON format with helpful messages and hints for resolution.

For detailed information about error types, response formats, and examples, see [ERROR_HANDLING.md](ERROR_HANDLING.md).

## API Usage

### Generate Quiz Report

**Endpoint**: `POST /api/quiz-reports/generate`

**Request Body**:
```json
{
  "quizCode": "sb-1.2.6-7",
  "totalMarks": 5,
  "adminNameNumber": "9999999999",
  "quizName": "Sample Quiz",
  "quizDate": "2025-11-26"
}
```

**Parameters**:
- `quizCode` (String, required): The quiz code to fetch results for (3-50 characters)
- `totalMarks` (Integer, required): Total marks for the quiz (1-1000, used for scaling and validation)
- `adminNameNumber` (String, optional): Admin's name or mobile number to filter out admin attempts (max 100 characters)
- `quizName` (String, optional): Name of the quiz (max 200 characters)  
- `quizDate` (String, optional): Date of the quiz (max 50 characters)

**Response**: 
- Content-Type: `application/zip`
- Downloads a ZIP file containing:
  - `{quizCode}_results.xlsx` - Excel report with all valid results
  - `{quizCode}_report.pdf` - PDF report with analysis and statistics

**Error Handling**: 
- The API provides comprehensive error messages for invalid inputs
- See [ERROR_HANDLING.md](ERROR_HANDLING.md) for detailed error response formats and examples

**Example using cURL**:
```bash
curl -X POST http://localhost:8081/api/quiz-reports/generate \
  -H "Content-Type: application/json" \
  -d '{"quizCode":"sb-1.2.6-7","totalMarks":5,"adminNameNumber":"9999999999","quizName":"Sample Quiz","quizDate":"2025-11-26"}' \
  --output quiz_reports.zip
```

### Health Check

**Endpoint**: `GET /api/quiz-reports/health`

**Response**: 
```json
{
  "success": true,
  "message": "Quiz Report Service is running on port 8081",
  "status": "UP",
  "timestamp": "2025-11-26T15:30:45"
}
```

### Test Endpoint

**Endpoint**: `POST /api/quiz-reports/test`

**Purpose**: Test request validation and JSON parsing

**Request Body**: Same as generate endpoint

**Response**: 
```json
{
  "success": true,
  "message": "TEST SUCCESS - Data received correctly",
  "receivedData": {
    "quizCode": "QUIZ123",
    "totalMarks": 100,
    "adminNameNumber": "Admin User"
  }
}
```

## Configuration

Edit `src/main/resources/application.properties`:

```properties
# Server port
server.port=8080

# Quiz Service API
quiz.service.base-url=https://microservices.givegita.com/quiz-service

# Temporary directory for report generation
report.temp.directory=${java.io.tmpdir}/quiz-reports
```

## Data Processing Rules

1. **Duplicate Filtering**: If same name or mobile appears multiple times, only the first attempt (earliest date) is kept
2. **Admin Filtering**: Quiz attempts by admin mobile are excluded
3. **Duration Validation**: 
   - Null duration entries are excluded and listed separately
   - Attempts completed in less than `totalMarks * 5` seconds are flagged as suspicious
4. **Marks Conversion**: `convertedMarks = round((originalMarks / 100) * totalMarks)`
5. **Sorting**: Primary by marks (descending), secondary by duration (ascending)
6. **Ranking**: Sequential ranking based on final sorted order

## Excel Report Structure

| Rank | Name | Marks | Duration | Remarks |
|------|------|-------|----------|---------|
| 1 | John Doe | 5 | 2m 30s | |
| 2 | Jane Smith | 4 | 1m 45s | |

## PDF Report Structure

### Page 1: Overview
- Top 10 participants table
- Total participants count
- Full marks achievers count
- Pie chart showing marks distribution

### Page 2: Excellence
- Complete list of participants who achieved full marks

### Page 3: Anomalies
- Suspicious results (completed too quickly)
- Duplicate attempts (names)
- Invalid duration data (names)

## Project Structure

```
quiz-report-generator/
├── src/
│   ├── main/
│   │   ├── java/com/givegita/quizreport/
│   │   │   ├── QuizReportGeneratorApplication.java
│   │   │   ├── controller/
│   │   │   │   └── QuizReportController.java
│   │   │   ├── service/
│   │   │   │   ├── QuizApiService.java
│   │   │   │   ├── DataProcessingService.java
│   │   │   │   ├── ExcelGenerationService.java
│   │   │   │   ├── PdfGenerationService.java
│   │   │   │   └── ReportService.java
│   │   │   ├── model/
│   │   │   │   ├── QuizResult.java
│   │   │   │   ├── QuizApiResponse.java
│   │   │   │   ├── ProcessedResult.java
│   │   │   │   └── ProcessedData.java
│   │   │   ├── dto/
│   │   │   │   └── QuizReportRequest.java
│   │   │   └── config/
│   │   │       └── WebConfig.java
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       └── java/
├── pom.xml
└── README.md
```

## Dependencies

- Spring Boot 3.2.0
- Apache POI 5.2.5 (Excel generation)
- iText 8.0.2 (PDF generation)
- JFreeChart 1.5.4 (Chart generation)
- Lombok (Optional, for cleaner code)

## Troubleshooting

### API Connection Issues
- Verify the quiz service URL is accessible
- Check your internet connection
- Ensure the quiz code exists in the system

### File Generation Issues
- Ensure the temp directory has write permissions
- Check available disk space
- Verify Java has sufficient heap memory

### Large Data Sets
- For quizzes with 200+ participants, allow extra processing time
- Increase JVM heap size if needed: `java -Xmx1024m -jar quiz-report-generator.jar`

## Future Enhancements

- Frontend UI for easier interaction
- Scheduled report generation
- Email notification with reports
- Database persistence for historical data
- Custom report templates
- More chart types and visualizations

## License

This project is proprietary and confidential.

## Support

For issues or questions, contact the development team.
