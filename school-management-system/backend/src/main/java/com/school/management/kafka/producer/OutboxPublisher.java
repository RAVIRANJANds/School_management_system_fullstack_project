package com.school.management.kafka.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.management.entity.OutboxEvent;
import com.school.management.enums.OutboxStatus;
import com.school.management.kafka.event.SchoolEvent;
import com.school.management.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Polls the outbox table every few seconds and publishes PENDING events.
 *
 * Guarantee: "at least once". If the app crashes after Kafka accepted the
 * message but before we mark the row PUBLISHED, the event is sent again on
 * restart. Consumers therefore ignore duplicate eventIds (idempotency).
 *
 * Note: with several app instances you would lock rows (SELECT ... FOR UPDATE
 * SKIP LOCKED) or use a CDC tool like Debezium. One instance keeps it simple.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OutboxPublisher {

    private static final int MAX_ATTEMPTS = 10;
    private static final String EVENT_PACKAGE = "com.school.management.kafka.event.";

    private final OutboxEventRepository outboxRepository;
    private final KafkaEventPublisher publisher;
    private final ObjectMapper objectMapper;

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:5000}")
    public void publishPending() {
        List<OutboxEvent> pending = outboxRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING);
        for (OutboxEvent row : pending) {
            try {
                SchoolEvent event = rebuild(row);
                // .get() waits for Kafka's acknowledgement before marking the row as published
                publisher.publish(row.getTopic(), event).get(10, TimeUnit.SECONDS);
                row.setStatus(OutboxStatus.PUBLISHED);
                row.setPublishedAt(LocalDateTime.now());
                row.setLastError(null);
            } catch (Exception ex) {
                if (ex instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                row.setAttempts(row.getAttempts() + 1);
                row.setLastError(truncate(ex.getMessage()));
                if (row.getAttempts() >= MAX_ATTEMPTS) {
                    row.setStatus(OutboxStatus.FAILED);
                    log.error("Outbox event {} FAILED after {} attempts", row.getEventId(), row.getAttempts());
                }
            }
            outboxRepository.save(row);
        }
    }

    private SchoolEvent rebuild(OutboxEvent row) throws Exception {
        // Only allow our own event classes - never instantiate arbitrary classes from DB data
        if (!row.getPayloadType().startsWith(EVENT_PACKAGE)) {
            throw new IllegalStateException("Unexpected payload type " + row.getPayloadType());
        }
        Class<?> type = Class.forName(row.getPayloadType());
        return (SchoolEvent) objectMapper.readValue(row.getPayload(), type);
    }

    private static String truncate(String message) {
        if (message == null) {
            return "unknown error";
        }
        return message.length() > 500 ? message.substring(0, 500) : message;
    }
}
