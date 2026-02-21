package com.smartzig.minion.exceptions;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(SlackClientException.class)
    public ResponseEntity<ErrorResponseVo> handleSlackClientException(
            SlackClientException ex,
            HttpServletRequest request) {
        ErrorResponseVo body = new ErrorResponseVo(
                ex.getCode(),
                ex.getMessage(),
                request.getRequestURI(),
                Instant.now()
        );
        if ("ACTIVITY_NOT_FOUND".equals(ex.getCode()) || "ANSWER_TYPE_NOT_FOUND".equals(ex.getCode())) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
        }
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(body);
    }

    @ExceptionHandler(SlackNotConfiguredException.class)
    public ResponseEntity<ErrorResponseVo> handleSlackNotConfigured(
            SlackNotConfiguredException ex,
            HttpServletRequest request) {
        ErrorResponseVo body = new ErrorResponseVo(
                ex.getCode(),
                ex.getMessage(),
                request.getRequestURI(),
                Instant.now()
        );
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(body);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseVo> handleMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {
        ErrorResponseVo body = new ErrorResponseVo(
                "INVALID_BODY",
                ex.getMessage() != null && !ex.getMessage().isBlank() ? ex.getMessage() : "Request body is invalid or not readable",
                request.getRequestURI(),
                Instant.now()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponseVo> handleValidationException(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining("; "));
        ErrorResponseVo body = new ErrorResponseVo(
                "VALIDATION_ERROR",
                message,
                request.getRequestURI(),
                Instant.now()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseVo> handleGenericException(
            Exception ex,
            HttpServletRequest request) {
        ErrorResponseVo body = new ErrorResponseVo(
                "INTERNAL_ERROR",
                ex.getMessage() != null ? ex.getMessage() : "Internal server error",
                request.getRequestURI(),
                Instant.now()
        );
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }
}
