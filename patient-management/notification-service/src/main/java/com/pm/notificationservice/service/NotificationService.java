package com.pm.notificationservice.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import patient.events.PatientEvent;

// Turns a patient event into a notification for the patient.
// A real implementation would call an email/SMS provider; here the message is only logged.
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    public String notify(PatientEvent event) {
        String message = buildMessage(event);
        log.info("Sending notification to {}: {}", event.getEmail(), message);
        return message;
    }

    String buildMessage(PatientEvent event) {
        return switch (event.getEventType()) {
            case "PATIENT_CREATED" -> "Welcome " + event.getName()
                    + ", your patient account has been created (id " + event.getPatientId() + ").";
            default -> "Update on your patient account (" + event.getEventType() + ").";
        };
    }
}
