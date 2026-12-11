package com.pm.analyticsservice;

import com.pm.analyticsservice.kafka.InvalidEventException;
import com.pm.analyticsservice.kafka.KafkaConsumer;
import org.junit.jupiter.api.Test;
import patient.events.PatientEvent;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AnalyticsServiceApplicationTests {

    private final KafkaConsumer consumer = new KafkaConsumer();

    private byte[] event(String id, String email, String type) {
        return PatientEvent.newBuilder().setPatientId(id).setName("John").setEmail(email)
                .setEventType(type).build().toByteArray();
    }

    @Test
    void validEventIsProcessedAndDuplicateIsIgnored() {
        byte[] e = event("1", "john@example.com", "PATIENT_CREATED");
        assertDoesNotThrow(() -> consumer.consumeEvent(e));
        assertDoesNotThrow(() -> consumer.consumeEvent(e)); // duplicate: ignored, no exception
    }

    @Test
    void invalidEventIsRejected() {
        assertThrows(InvalidEventException.class,
                () -> consumer.consumeEvent(event("", "john@example.com", "PATIENT_CREATED")));
    }

    @Test
    void garbageBytesAreRejected() {
        assertThrows(InvalidEventException.class, () -> consumer.consumeEvent(new byte[]{1, 2, 3}));
    }
}
