package com.pm.patientservice.exception;

// Thrown when a requested patient doesn't exist; handled by GlobalExceptionHandler to return a clean error response.
public class PatientNotFoundException extends RuntimeException {
    public PatientNotFoundException(String message) {
        super(message);
    }
}
