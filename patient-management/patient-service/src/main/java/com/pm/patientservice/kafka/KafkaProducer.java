package com.pm.patientservice.kafka;

import com.pm.patientservice.model.Patient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import patient.events.PatientEvent;

// Publishes patient events to Kafka so other services (e.g. analytics) can react asynchronously.
@Service
public class KafkaProducer {

    private static final Logger log = LoggerFactory.getLogger(KafkaProducer.class);
    static final String TOPIC = "patient";

    // Key = String, value = protobuf event serialized to bytes (see application.properties).
    private final KafkaTemplate<String, byte[]> kafkaTemplate;

    public KafkaProducer(KafkaTemplate<String, byte[]> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendEvent(Patient patient) {
        String patientId = patient.getId().toString();

        PatientEvent event = PatientEvent.newBuilder()
                .setPatientId(patientId)
                .setName(patient.getName())
                .setEmail(patient.getEmail())
                .setEventType("PATIENT_CREATED")
                .build();

        try {
            // Message key = patientId: all events of one patient go to the same partition, keeping their order.
            kafkaTemplate.send(TOPIC, patientId, event.toByteArray())
                    .whenComplete((result, ex) -> {
                        if (ex != null) {
                            log.error("Failed to publish PatientCreated event for patient {}: {}",
                                    patientId, ex.getMessage());
                        } else {
                            log.info("Published PatientCreated event for patient {} to {}-{}@{}",
                                    patientId,
                                    result.getRecordMetadata().topic(),
                                    result.getRecordMetadata().partition(),
                                    result.getRecordMetadata().offset());
                        }
                    });
        } catch (Exception e) {
            // Do not fail the API call because analytics could not be notified.
            log.error("Error sending PatientCreated event for patient {}: {}", patientId, e.getMessage());
        }
    }
}
