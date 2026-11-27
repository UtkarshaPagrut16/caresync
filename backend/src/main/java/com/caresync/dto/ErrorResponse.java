package com.caresync.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Standard shape for every API error:
 * { "success": false, "status": 409, "error": "Conflict",
 *   "message": "Dr. Mehta already has an appointment at 10:30", "path": "/api/appointments",
 *   "fieldErrors": { "email": "must be a valid email" }, "timestamp": "..." }
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErrorResponse(
        boolean success,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors,
        LocalDateTime timestamp) {

    public static ErrorResponse of(HttpStatus status, String message, String path) {
        return new ErrorResponse(false, status.value(), status.getReasonPhrase(),
                message, path, null, LocalDateTime.now());
    }

    public static ErrorResponse withFieldErrors(HttpStatus status, String message, String path,
                                                Map<String, String> fieldErrors) {
        return new ErrorResponse(false, status.value(), status.getReasonPhrase(),
                message, path, fieldErrors, LocalDateTime.now());
    }
}
