package com.school.management.kafka.producer;

import com.school.management.kafka.event.SchoolEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Thin wrapper around KafkaTemplate.
 *
 * The event object is turned into JSON bytes by JsonSerializer (configured in
 * application.yml). The serializer also adds a "__TypeId__" header with the
 * Java class name so the consumer's JsonDeserializer can rebuild the right record.
 *
 * The message KEY is the aggregate id: Kafka sends all messages with the same
 * key to the same partition, which keeps events about one record in order.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class KafkaEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    /** Asynchronous: returns immediately, the result is logged when Kafka answers. */
    public CompletableFuture<SendResult<String, Object>> publish(String topic, SchoolEvent event) {
        return kafkaTemplate.send(topic, event.aggregateId(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish {} (eventId={}) to {}: {}",
                                event.eventType(), event.eventId(), topic, ex.getMessage());
                    } else {
                        log.info("Published {} eventId={} -> {}-{}@{}", event.eventType(), event.eventId(),
                                topic, result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                    }
                });
    }
}
