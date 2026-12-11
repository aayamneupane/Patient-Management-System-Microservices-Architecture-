package com.pm.patientservice.exception;

// Thrown when the Billing Service cannot be reached or rejects the gRPC call.
public class BillingServiceUnavailableException extends RuntimeException {
    public BillingServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
