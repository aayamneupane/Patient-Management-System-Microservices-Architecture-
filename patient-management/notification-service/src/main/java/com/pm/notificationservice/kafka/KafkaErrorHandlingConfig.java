package com.pm.notificationservice.kafka;

import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

// Spring Boot picks up this CommonErrorHandler bean for every @KafkaListener.
@Configuration
public class KafkaErrorHandlingConfig {

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaOperations<Object, Object> kafkaOperations) {
        // After retries are exhausted, publish the failed record to "<topic>.DLT" (dead-letter topic).
        // Partition 0 is used explicitly because the DLT is auto-created with a single partition.
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaOperations,
                (record, ex) -> new TopicPartition(record.topic() + ".DLT", 0));

        // Retry a failed record 3 times, 1 second apart.
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3));

        // Invalid/undecodable events can never succeed, so skip retries and dead-letter them immediately.
        handler.addNotRetryableExceptions(InvalidEventException.class);
        return handler;
    }
}
