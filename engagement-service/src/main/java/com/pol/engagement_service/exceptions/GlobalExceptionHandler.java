package com.pol.engagement_service.exceptions;

import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;


import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // Handle validation errors
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ResponseDTO<Void>> handleValidationExceptions(ConstraintViolationException ex) {
        ResponseDTO<Void> response = ResponseDTO.<Void>builder()
                .success(false)
                .message("Validation failed: " + ex.getMessage())
                .data(null)
                .build();
        System.out.println("EXCEPTION OCCURRED");
        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
    }

    // Handle other runtime exceptions
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ResponseDTO<Void>> handleGeneralExceptions(Exception ex) {
        ResponseDTO<Void> response = ResponseDTO.<Void>builder()
                .success(false)
                .message("Error occurred: " + ex.getMessage())
                .data(null)
                .build();
        return new ResponseEntity<>(response, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
