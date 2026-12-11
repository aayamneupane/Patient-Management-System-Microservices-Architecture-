package com.pm.notificationservice.kafka;

import com.google.protobuf.InvalidProtocolBufferException;
import com.pm.notificationservice.service.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import patient.events.PatientEvent;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

// Consumes the same "patient" topic as the Analytics Service, but with its own consumer group,
// so every event is delivered to both services independently.
@Service
public class KafkaConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaConsumer.class);
    private static final int MAX_REMEMBERED_EVENTS = 10_000;

    private final NotificationService notificationService;

    // Kafka delivers at-least-once: remember recent "patientId:eventType" keys so a patient is never notified twice.
    private final Set<String> processedEvents = Collections.synchronizedSet(new LinkedHashSet<>());

    public KafkaConsumer(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // groupId "notification-service" gives this service its own offsets, separate from analytics-service.
    @KafkaListener(topics = "patient", groupId = "notification-service")
    public void consumeEvent(byte[] event) {
        PatientEvent patientEvent = deserialize(event);
        validate(patientEvent);

        String eventKey = patientEvent.getPatientId() + ":" + patientEvent.getEventType();
        if (!markProcessed(eventKey)) {
            log.warn("Duplicate event ignored: {}", eventKey);
            return;
        }

        try {
            notificationService.notify(patientEvent);
        } catch (RuntimeException e) {
            // let the retry process it again, then hand over to the error handler (retries / dead-letter topic)
            processedEvents.remove(eventKey);
            throw e;
        }
    }

    // Bytes -> PatientEvent (protobuf). A corrupt message can never succeed on retry, so it is
    // wrapped in InvalidEventException, which the error handler sends straight to the dead-letter topic.
    private PatientEvent deserialize(byte[] event) {
        try {
            return PatientEvent.parseFrom(event);
        } catch (InvalidProtocolBufferException e) {
            log.error("Error deserializing event: {}", e.getMessage());
            throw new InvalidEventException("Could not deserialize event", e);
        }
    }

    // Protobuf fields default to "" when absent, so a missing field shows up as blank, not null.
    private void validate(PatientEvent patientEvent) {
        if (patientEvent.getPatientId().isBlank() || patientEvent.getEmail().isBlank()
                || patientEvent.getEventType().isBlank()) {
            log.error("Invalid event, missing required fields: {}", patientEvent);
            throw new InvalidEventException("Event is missing patientId, email or eventType");
        }
    }

    // Returns false if this event was already seen. Synchronized so check-and-add is one atomic step;
    // once the set holds more than 10,000 keys, the oldest one is dropped to keep memory bounded.
    private boolean markProcessed(String eventKey) {
        synchronized (processedEvents) {
            if (!processedEvents.add(eventKey)) {
                return false;
            }
            if (processedEvents.size() > MAX_REMEMBERED_EVENTS) {
                var oldest = processedEvents.iterator();
                oldest.next();
                oldest.remove();
            }
            return true;
        }
    }
}
