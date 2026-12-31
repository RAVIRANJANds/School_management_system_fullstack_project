package com.school.management.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.management.entity.AuditLog;
import com.school.management.kafka.KafkaTopics;
import com.school.management.kafka.event.SchoolEvent;
import com.school.management.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Consumer group "school-audit-group": writes EVERY event into audit_logs.
 *
 * Consumer groups: each group receives its own copy of every message.
 * NotificationEventConsumer is in a different group, so both consumers see the
 * same events independently. Within ONE group, partitions are shared among
 * instances, so running 3 copies of the app splits the load.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditEventConsumer {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = {KafkaTopics.STUDENT_REGISTERED, KafkaTopics.BOOK_ISSUED,
                    KafkaTopics.BOOK_RETURNED, KafkaTopics.FEE_PAYMENT_COMPLETED},
            groupId = KafkaTopics.AUDIT_GROUP)
    public void consume(@Payload SchoolEvent event,
                        @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) throws Exception {
        log.info("[audit] received {} eventId={} from {}", event.eventType(), event.eventId(), topic);

        // Idempotency: the same event may be delivered twice - process it once.
        if (auditLogRepository.existsByEventId(event.eventId())) {
            log.info("[audit] duplicate eventId={} ignored", event.eventId());
            return;
        }

        AuditLog entry = new AuditLog();
        entry.setEventId(event.eventId());
        entry.setEventType(event.eventType());
        entry.setEntityType(event.aggregateType());
        entry.setEntityId(event.aggregateId());
        entry.setSourceTopic(topic);
        entry.setDetails(objectMapper.writeValueAsString(event));
        try {
            auditLogRepository.save(entry);
        } catch (DataIntegrityViolationException duplicate) {
            // Two deliveries raced past the exists() check - the unique index caught it.
            log.info("[audit] duplicate eventId={} rejected by unique index", event.eventId());
        }
    }
}
