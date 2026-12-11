package com.pm.notificationservice.kafka;

// Thrown for events that are malformed or missing required fields (not worth retrying).
public class InvalidEventException extends RuntimeException {
    public InvalidEventException(String message, Throwable cause) {
        super(message, cause);
    }

    public InvalidEventException(String message) {
        super(message);
    }
}
