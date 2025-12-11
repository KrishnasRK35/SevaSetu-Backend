# Quiz Report Generator - Test Examples

## Testing with Postman or cURL

### Example 1: Basic Request

**cURL Command**:
```bash
curl -X POST http://localhost:8080/api/quiz-reports/generate \
  -H "Content-Type: application/json" \
  -d '{
    "quizCode": "sb-1.2.6-7",
    "totalMarks": 5,
    "adminMobile": "9876543210"
  }' \
  --output quiz_reports.zip
```

**Postman**:
- Method: POST
- URL: `http://localhost:8080/api/quiz-reports/generate`
- Headers: `Content-Type: application/json`
- Body (raw JSON):
```json
{
  "quizCode": "sb-1.2.6-7",
  "totalMarks": 5,
  "adminMobile": "9876543210"
}
```
- Save Response to File

### Example 2: Different Quiz Code

```bash
curl -X POST http://localhost:8080/api/quiz-reports/generate \
  -H "Content-Type: application/json" \
  -d '{
    "quizCode": "sb-2.1.3-5",
    "totalMarks": 10,
    "adminMobile": "1234567890"
  }' \
  --output sb-2.1.3-5_reports.zip
```

### Example 3: Health Check

```bash
curl http://localhost:8080/api/quiz-reports/health
```

Expected Response: `Quiz Report Service is running`

## Understanding the Data Processing

Given this sample input from API:
```json
{
  "success": true,
  "messageCode": "QUIZ_RESULT_FETCHED",
  "data": [
    {
      "quiz": "sb-1.2.6-7",
      "name": "Usha visaria",
      "gender": "female",
      "category": "full",
      "marks": 60,
      "mobile": "7021559629",
      "quizDate": "2025-11-13T18:49:02.027Z",
      "durationInSecond": 383,
      "duration": "6m 23s"
    },
    {
      "quiz": "sb-1.2.6-7",
      "name": "Deepti Shrivastava",
      "gender": "female",
      "category": "noninit",
      "marks": 100,
      "mobile": "9982338665",
      "quizDate": "2025-11-13T14:56:55.929Z",
      "durationInSecond": 99,
      "duration": "1m 39s"
    }
  ]
}
```

**If totalMarks = 5**:
- Usha visaria: marks = round((60/100) * 5) = 3
- Deepti Shrivastava: marks = round((100/100) * 5) = 5

**If totalMarks = 10**:
- Usha visaria: marks = round((60/100) * 10) = 6
- Deepti Shrivastava: marks = round((100/100) * 10) = 10

## Expected Output Files

After successful execution, you'll receive a ZIP file containing:

1. **Excel File** (`{quizCode}_results.xlsx`):
   - Sheet: "Quiz Results"
   - Columns: Rank, Name, Marks, Duration, Remarks
   - All valid participants sorted by marks and duration

2. **PDF File** (`{quizCode}_report.pdf`):
   - **Page 1**: 
     - Title: "Quiz Results Report - Top 10"
     - Statistics: Total participants, Full marks achievers
     - Table: Top 10 participants
     - Pie Chart: Marks distribution
   
   - **Page 2**:
     - Title: "Participants with Full Marks"
     - Table: All participants who achieved full marks
   
   - **Page 3**:
     - Title: "Anomalies and Exclusions"
     - Section 1: Suspicious Results (too fast)
     - Section 2: Duplicate Attempts
     - Section 3: Invalid Duration Data

## Testing Different Scenarios

### Scenario 1: Duplicate Detection
If the API returns two entries for same person:
```json
[
  {
    "name": "John Doe",
    "mobile": "1111111111",
    "marks": 80,
    "quizDate": "2025-11-13T10:00:00.000Z",
    "duration": "5m 30s",
    "durationInSecond": 330
  },
  {
    "name": "John Doe",
    "mobile": "1111111111",
    "marks": 90,
    "quizDate": "2025-11-13T11:00:00.000Z",
    "duration": "4m 20s",
    "durationInSecond": 260
  }
]
```
**Result**: Only the first attempt (10:00) will be included in valid results. "John Doe" will appear in duplicates list.

### Scenario 2: Too Fast Completion
If totalMarks = 5 (minimum duration = 25 seconds):
```json
{
  "name": "Speed Runner",
  "marks": 100,
  "durationInSecond": 20,
  "duration": "20s"
}
```
**Result**: This will be flagged as suspicious and appear on Page 3 of PDF.

### Scenario 3: Admin Filter
If adminMobile = "9999999999":
```json
{
  "name": "Admin User",
  "mobile": "9999999999",
  "marks": 100,
  "duration": "2m 30s"
}
```
**Result**: This entry will be completely excluded from all reports.

### Scenario 4: Null Duration
```json
{
  "name": "Incomplete User",
  "marks": 80,
  "duration": null,
  "durationInSecond": null
}
```
**Result**: Excluded from valid results, name appears in "Invalid Duration Data" section on Page 3.

## Error Handling

### Invalid Quiz Code
Request:
```json
{
  "quizCode": "invalid-code",
  "totalMarks": 5,
  "adminMobile": "1234567890"
}
```
Response: HTTP 500 with error message (API returns no data)

### Missing Required Fields
Request:
```json
{
  "quizCode": "sb-1.2.6-7"
}
```
Response: HTTP 400 Bad Request

### Invalid Total Marks
Request:
```json
{
  "quizCode": "sb-1.2.6-7",
  "totalMarks": 0,
  "adminMobile": "1234567890"
}
```
Response: HTTP 400 Bad Request

## Performance Notes

- **Small datasets** (<50 participants): ~2-3 seconds
- **Medium datasets** (50-200 participants): ~5-10 seconds
- **Large datasets** (>200 participants): ~15-30 seconds

Processing time includes:
- API call
- Data processing
- Excel generation
- PDF generation (with chart rendering)
- ZIP compression
