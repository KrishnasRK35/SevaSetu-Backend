# Error Handling Documentation

This document outlines the comprehensive error handling implemented in the Quiz Report Generator application to provide clear and helpful feedback to users when invalid input or errors occur.

## Error Response Format

All error responses follow a standardized format:

```json
{
  "timestamp": "2025-11-26 15:30:45",
  "success": false,
  "error": "ERROR_CODE",
  "message": "Human-readable error message",
  "details": "Additional technical details (optional)",
  "hint": "Helpful suggestion for resolving the issue",
  "fieldErrors": {  // Only for validation errors
    "fieldName": "Field-specific error message"
  }
}
```

## Input Validation

### QuizReportRequest Validation Rules

| Field | Rules | Error Messages |
|-------|-------|----------------|
| `quizCode` | Required, 3-50 characters | "Quiz code is required and cannot be empty", "Quiz code must be between 3 and 50 characters" |
| `totalMarks` | Required, 1-1000 | "Total marks is required", "Total marks must be at least 1", "Total marks cannot exceed 1000" |
| `adminNameNumber` | Optional, max 100 characters | "Admin name/number cannot exceed 100 characters" |
| `quizName` | Optional, max 200 characters | "Quiz name cannot exceed 200 characters" |
| `quizDate` | Optional, max 50 characters | "Quiz date cannot exceed 50 characters" |

### Example Validation Error Response

```json
{
  "timestamp": "2025-11-26 15:30:45",
  "success": false,
  "error": "VALIDATION_ERROR",
  "message": "Invalid input data provided",
  "hint": "Please check the field errors and provide valid input",
  "fieldErrors": {
    "quizCode": "Quiz code is required and cannot be empty",
    "totalMarks": "Total marks must be at least 1"
  }
}
```

## Error Types and Responses

### 1. Validation Errors (400 Bad Request)

**Triggers:**
- Missing required fields
- Invalid field values
- Field length violations

**Response Example:**
```json
{
  "timestamp": "2025-11-26 15:30:45",
  "success": false,
  "error": "VALIDATION_ERROR",
  "message": "Invalid input data provided",
  "hint": "Please check the field errors and provide valid input",
  "fieldErrors": {
    "totalMarks": "Total marks must be at least 1"
  }
}
```

### 2. JSON Parse Errors (400 Bad Request)

**Triggers:**
- Invalid JSON syntax
- Malformed JSON structure

**Response Example:**
```json
{
  "timestamp": "2025-11-26 15:30:45",
  "success": false,
  "error": "JSON_PARSE_ERROR",
  "message": "The request body contains invalid JSON",
  "details": "Unexpected token at line 3, column 15",
  "hint": "Please check your JSON syntax and try again"
}
```

### 3. Invalid Request Format (400 Bad Request)

**Triggers:**
- Missing request body
- Empty request body

**Response Example:**
```json
{
  "timestamp": "2025-11-26 15:30:45",
  "success": false,
  "error": "INVALID_REQUEST_FORMAT",
  "message": "Request body is missing or malformed",
  "hint": "Ensure your request has a valid JSON body with required fields"
}
```

### 4. Type Mismatch Errors (400 Bad Request)

**Triggers:**
- Wrong data types for parameters
- String provided where integer expected

**Response Example:**
```json
{
  "timestamp": "2025-11-26 15:30:45",
  "success": false,
  "error": "TYPE_MISMATCH_ERROR",
  "message": "Parameter 'totalMarks' should be of type Integer but received: abc",
  "hint": "Please provide the parameter in the correct format"
}
```

### 5. Unsupported Media Type (415)

**Triggers:**
- Wrong Content-Type header
- Missing Content-Type header

**Response Example:**
```json
{
  "timestamp": "2025-11-26 15:30:45",
  "success": false,
  "error": "UNSUPPORTED_MEDIA_TYPE",
  "message": "The request content type is not supported",
  "details": "Supported types: [application/json]",
  "hint": "Use 'application/json' as the Content-Type header"
}
```

### 6. Method Not Allowed (405)

**Triggers:**
- Using wrong HTTP method for endpoint

**Response Example:**
```json
{
  "timestamp": "2025-11-26 15:30:45",
  "success": false,
  "error": "METHOD_NOT_ALLOWED",
  "message": "HTTP method 'GET' is not supported for this endpoint",
  "details": "Supported methods: [POST]",
  "hint": "Use one of the supported HTTP methods"
}
```

### 7. Quiz API Errors (400/500)

**Triggers:**
- External API failures
- Invalid quiz codes

**Response Example:**
```json
{
  "timestamp": "2025-11-26 15:30:45",
  "success": false,
  "error": "QUIZ_API_ERROR",
  "message": "Quiz not found",
  "details": "Status Code: 404",
  "hint": "There was an issue accessing the quiz data. Please verify the quiz code and try again"
}
```

### 8. Internal Server Errors (500)

**Triggers:**
- Unexpected application errors
- System failures

**Response Example:**
```json
{
  "timestamp": "2025-11-26 15:30:45",
  "success": false,
  "error": "INTERNAL_SERVER_ERROR",
  "message": "An unexpected error occurred",
  "details": "NullPointerException at line 45",
  "hint": "Please try again later or contact support if the problem persists"
}
```

## Success Response Format

Successful responses also follow a standardized format:

```json
{
  "timestamp": "2025-11-26 15:30:45",
  "success": true,
  "data": {
    // Response data here
  }
}
```

## Testing Error Handling

### Valid Request Example

```bash
curl -X POST http://localhost:8081/api/quiz-reports/test \
  -H "Content-Type: application/json" \
  -d '{
    "quizCode": "QUIZ123",
    "totalMarks": 100,
    "adminNameNumber": "Admin User",
    "quizName": "Sample Quiz",
    "quizDate": "2025-11-26"
  }'
```

### Invalid Request Examples

#### Missing Required Field
```bash
curl -X POST http://localhost:8081/api/quiz-reports/test \
  -H "Content-Type: application/json" \
  -d '{
    "totalMarks": 100
  }'
```

#### Invalid Data Type
```bash
curl -X POST http://localhost:8081/api/quiz-reports/test \
  -H "Content-Type: application/json" \
  -d '{
    "quizCode": "QUIZ123",
    "totalMarks": "invalid_number"
  }'
```

#### Invalid JSON
```bash
curl -X POST http://localhost:8081/api/quiz-reports/test \
  -H "Content-Type: application/json" \
  -d '{
    "quizCode": "QUIZ123",
    "totalMarks": 100,
  }'
```

## Best Practices for Frontend Integration

1. **Always check the `success` field** in the response to determine if the request was successful.

2. **Handle validation errors** by checking for `fieldErrors` and displaying field-specific messages.

3. **Show user-friendly messages** from the `message` field rather than technical details.

4. **Provide hints** from the `hint` field to help users resolve issues.

5. **Log technical details** for debugging while showing user-friendly messages to end users.

6. **Handle different error types** appropriately (e.g., show form validation errors differently from system errors).

## Implementation Details

The error handling is implemented using:

- **Bean Validation** (`@Valid`, `@NotBlank`, `@Size`, etc.) for input validation
- **Global Exception Handler** (`@ControllerAdvice`) for centralized error processing
- **Custom Exception Classes** for application-specific errors
- **Error Response Builder** for consistent response formatting
- **Comprehensive Logging** for debugging and monitoring