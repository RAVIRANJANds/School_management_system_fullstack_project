package com.school.management.kafka.producer;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.school.management.entity.OutboxEvent;
import com.school.management.kafka.event.SchoolEvent;
import com.school.management.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * TRANSACTIONAL OUTBOX - solving the dual-write problem.
 *
 * Problem: "save payment in MySQL" and "send event to Kafka" are two different
 * systems. One can succeed while the other fails, leaving them inconsistent.
 *
 * Solution: instead of sending to Kafka directly, we INSERT the event into the
 * outbox_events table in the SAME database transaction as the payment.
 * Either both rows are committed or neither is. A background job
 * (OutboxPublisher) later reads pending rows and sends them to Kafka.
 *
 * Propagation.MANDATORY: this method refuses to run outside an existing
 * transaction, because writing an outbox row on its own would defeat the purpose.
 */
@Service
@RequiredArgsConstructor
public class OutboxService {

    private final OutboxEventRepository outboxRepository;
    private final ObjectMapper objectMapper;

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(String topic, SchoolEvent event) {
        OutboxEvent row = new OutboxEvent();
        row.setEventId(event.eventId());
        row.setAggregateType(event.aggregateType());
        row.setAggregateId(event.aggregateId());
        row.setEventType(event.eventType());
        row.setTopic(topic);
        row.setPayloadType(event.getClass().getName());
        try {
            row.setPayload(objectMapper.writeValueAsString(event));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize event " + event.eventType(), e);
        }
        outboxRepository.save(row);
    }
}
