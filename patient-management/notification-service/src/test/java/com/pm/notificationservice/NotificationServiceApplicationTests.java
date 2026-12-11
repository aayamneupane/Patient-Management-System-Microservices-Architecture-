package com.pm.notificationservice;

import com.pm.notificationservice.kafka.InvalidEventException;
import com.pm.notificationservice.kafka.KafkaConsumer;
import com.pm.notificationservice.service.NotificationService;
import org.junit.jupiter.api.Test;
import patient.events.PatientEvent;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NotificationServiceApplicationTests {

    // counts how many notifications were actually sent
    static class CountingNotificationService extends NotificationService {
        int sent = 0;

        @Override
        public String notify(PatientEvent event) {
            sent++;
            return super.notify(event);
        }
    }

    private final CountingNotificationService notifications = new CountingNotificationService();
    private final KafkaConsumer consumer = new KafkaConsumer(notifications);

    private byte[] event(String id, String email, String type) {
        return PatientEvent.newBuilder().setPatientId(id).setName("John").setEmail(email)
                .setEventType(type).build().toByteArray();
    }

    @Test
    void validEventSendsOneNotificationAndDuplicateIsIgnored() {
        byte[] e = event("1", "john@example.com", "PATIENT_CREATED");
        assertDoesNotThrow(() -> consumer.consumeEvent(e));
        assertDoesNotThrow(() -> consumer.consumeEvent(e));
        assertEquals(1, notifications.sent);
    }

    @Test
    void invalidEventIsRejectedWithoutNotification() {
        assertThrows(InvalidEventException.class,
                () -> consumer.consumeEvent(event("", "john@example.com", "PATIENT_CREATED")));
        assertEquals(0, notifications.sent);
    }

    @Test
    void garbageBytesAreRejected() {
        assertThrows(InvalidEventException.class, () -> consumer.consumeEvent(new byte[]{1, 2, 3}));
    }

    @Test
    void messageIsBuiltFromEvent() {
        PatientEvent e = PatientEvent.newBuilder().setPatientId("7").setName("Ann").setEmail("a@x.com")
                .setEventType("PATIENT_CREATED").build();
        assertEquals("Welcome Ann, your patient account has been created (id 7).",
                new NotificationService().notify(e));
    }
}
