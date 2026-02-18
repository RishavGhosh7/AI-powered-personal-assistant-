package com.productivity.agent.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorBody> handleValidation(MethodArgumentNotValidException ex, jakarta.servlet.http.HttpServletRequest request) {
        String details = ex.getBindingResult().getFieldErrors().stream()
            .map(e -> e.getField() + ": " + e.getDefaultMessage())
            .collect(Collectors.joining("; "));
        ErrorBody body = new ErrorBody();
        body.setTimestamp(Instant.now().toString());
        body.setPath(request.getRequestURI());
        body.setStatus(HttpStatus.BAD_REQUEST.value());
        body.setError("Validation Failed");
        body.setMessage("Invalid request");
        body.setDetails(details);
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(TaskNotFoundException.class)
    public ResponseEntity<ErrorBody> handleTaskNotFound(TaskNotFoundException ex, jakarta.servlet.http.HttpServletRequest request) {
        ErrorBody body = new ErrorBody();
        body.setTimestamp(Instant.now().toString());
        body.setPath(request.getRequestURI());
        body.setStatus(HttpStatus.NOT_FOUND.value());
        body.setError("Not Found");
        body.setMessage(ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    @ExceptionHandler({ ResourceAccessException.class, HttpServerErrorException.class, HttpClientErrorException.class })
    public ResponseEntity<ErrorBody> handleOllamaUnavailable(Exception ex, jakarta.servlet.http.HttpServletRequest request) {
        log.warn("AI service unreachable or error: {}", ex.getMessage());
        ErrorBody body = new ErrorBody();
        body.setTimestamp(Instant.now().toString());
        body.setPath(request.getRequestURI());
        body.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
        body.setError("Service Unavailable");
        String message = "Chat needs Ollama. Start Ollama, then run: ollama pull mistral";
        if (ex instanceof HttpClientErrorException) {
            message = "Ollama model may be missing. Run: ollama pull mistral";
        } else if (ex instanceof ResourceAccessException) {
            message = "Ollama is not running. Start Ollama (e.g. ollama serve), then run: ollama pull mistral";
        }
        body.setMessage(message);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorBody> handleIllegalArgument(IllegalArgumentException ex, jakarta.servlet.http.HttpServletRequest request) {
        ErrorBody body = new ErrorBody();
        body.setTimestamp(Instant.now().toString());
        body.setPath(request.getRequestURI());
        body.setStatus(HttpStatus.BAD_REQUEST.value());
        body.setError("Bad Request");
        body.setMessage(ex.getMessage());
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorBody> handleResponseStatus(ResponseStatusException ex, jakarta.servlet.http.HttpServletRequest request) {
        ErrorBody body = new ErrorBody();
        body.setTimestamp(Instant.now().toString());
        body.setPath(request.getRequestURI());
        body.setStatus(ex.getStatusCode().value());
        body.setError(ex.getReason());
        body.setMessage(ex.getMessage());
        return ResponseEntity.status(ex.getStatusCode()).body(body);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorBody> handleIllegalState(IllegalStateException ex, jakarta.servlet.http.HttpServletRequest request) {
        boolean authRequired = ex.getMessage() != null && ex.getMessage().toLowerCase().contains("authentication");
        ErrorBody body = new ErrorBody();
        body.setTimestamp(Instant.now().toString());
        body.setPath(request.getRequestURI());
        body.setStatus(authRequired ? HttpStatus.UNAUTHORIZED.value() : HttpStatus.BAD_REQUEST.value());
        body.setError(authRequired ? "Unauthorized" : "Bad Request");
        body.setMessage(authRequired ? "Please sign in again" : ex.getMessage());
        return ResponseEntity.status(body.getStatus()).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorBody> handleGeneric(Exception ex, jakarta.servlet.http.HttpServletRequest request) {
        log.error("Unhandled error at {}: {}", request.getRequestURI(), ex.getMessage(), ex);
        ErrorBody body = new ErrorBody();
        body.setTimestamp(Instant.now().toString());
        body.setPath(request.getRequestURI());
        body.setStatus(HttpStatus.INTERNAL_SERVER_ERROR.value());
        body.setError("Internal Server Error");
        String msg = ex.getMessage();
        boolean isAuthEndpoint = request.getRequestURI() != null && request.getRequestURI().contains("/api/auth/");
        body.setMessage(isAuthEndpoint && msg != null && !msg.isBlank() ? msg : "An unexpected error occurred");
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }

    public static class ErrorBody {
        private String timestamp;
        private String path;
        private int status;
        private String error;
        private String message;
        private String details;
        public String getTimestamp() { return timestamp; }
        public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
        public String getPath() { return path; }
        public void setPath(String path) { this.path = path; }
        public int getStatus() { return status; }
        public void setStatus(int status) { this.status = status; }
        public String getError() { return error; }
        public void setError(String error) { this.error = error; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getDetails() { return details; }
        public void setDetails(String details) { this.details = details; }
    }
}
