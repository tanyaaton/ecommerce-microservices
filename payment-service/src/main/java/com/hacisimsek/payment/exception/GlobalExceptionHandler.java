package com.hacisimsek.payment.exception;

import com.hacisimsek.payment.dto.NotApplicableResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<NotApplicableResponse> handleResourceNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.ok(new NotApplicableResponse(ex.getMessage()));
    }
}

// Made with Bob
