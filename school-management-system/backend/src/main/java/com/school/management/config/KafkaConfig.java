package com.school.management.config;

import com.school.management.kafka.KafkaTopics;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Kafka setup. Producer/consumer serializers and the broker address come from
 * spring.kafka.* in application.yml (you configure the address yourself).
 */
@Slf4j
@Configuration
public class KafkaConfig {

    /** Spring's KafkaAdmin creates these topics on startup if they don't exist. */
    @Bean
    public NewTopic studentRegisteredTopic() {
        return TopicBuilder.name(KafkaTopics.STUDENT_REGISTERED).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic bookIssuedTopic() {
        return TopicBuilder.name(KafkaTopics.BOOK_ISSUED).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic bookReturnedTopic() {
        return TopicBuilder.name(KafkaTopics.BOOK_RETURNED).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic feePaymentCompletedTopic() {
        return TopicBuilder.name(KafkaTopics.FEE_PAYMENT_COMPLETED).partitions(3).replicas(1).build();
    }

    /**
     * Consumer error handling:
     *  - retry a failing message 3 times, 1 second apart
     *  - then publish it to "<topic>.DLT" (dead-letter topic) so it is not lost
     *    and does not block the messages behind it
     *  - messages that cannot even be deserialized are sent to the DLT at once
     * Spring Boot plugs this bean into every @KafkaListener automatically.
     */
    @Bean
    public CommonErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate);
        DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 3));
        handler.addNotRetryableExceptions(DeserializationException.class, IllegalArgumentException.class);
        handler.setRetryListeners((record, ex, attempt) ->
                log.warn("Kafka retry {} for topic={} offset={}: {}", attempt, record.topic(), record.offset(),
                        ex.getMessage()));
        return handler;
    }
}
