package com.school.management.kafka;

import com.school.management.kafka.event.SchoolEvent;
import com.school.management.kafka.event.StudentRegisteredEvent;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;

import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Starts a real (in-memory) Kafka broker and checks that an event survives the
 * trip: Java record -> JSON bytes (JsonSerializer) -> topic -> JSON bytes ->
 * Java record (JsonDeserializer, using the __TypeId__ header). No external Kafka needed.
 */
@EmbeddedKafka(partitions = 1, topics = KafkaTopics.STUDENT_REGISTERED)
class KafkaEventSerializationTest {

    @Test
    void studentRegisteredEventRoundTrip(EmbeddedKafkaBroker broker) throws Exception {
        Map<String, Object> producerProps = KafkaTestUtils.producerProps(broker);
        producerProps.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        producerProps.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);
        KafkaTemplate<String, Object> template = new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(producerProps));

        Map<String, Object> consumerProps = KafkaTestUtils.consumerProps("test-group", "true", broker);
        consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, JsonDeserializer.class);
        consumerProps.put(JsonDeserializer.TRUSTED_PACKAGES, "com.school.management.kafka.event");
        // keep the __TypeId__ header after deserializing so the test can inspect it
        consumerProps.put(JsonDeserializer.REMOVE_TYPE_INFO_HEADERS, false);

        StudentRegisteredEvent sent = StudentRegisteredEvent.of(42L, "ADM042", "Asha Verma", "asha@school.test",
                10L, "Grade 5", "A");
        template.send(KafkaTopics.STUDENT_REGISTERED, sent.aggregateId(), sent).get();

        try (Consumer<String, Object> consumer =
                     new DefaultKafkaConsumerFactory<String, Object>(consumerProps).createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(consumer, KafkaTopics.STUDENT_REGISTERED);
            ConsumerRecord<String, Object> received =
                    KafkaTestUtils.getSingleRecord(consumer, KafkaTopics.STUDENT_REGISTERED, Duration.ofSeconds(10));

            assertThat(received.key()).isEqualTo("42");                       // key = aggregate id
            assertThat(received.value()).isInstanceOf(SchoolEvent.class);    // rebuilt as our record
            assertThat(received.value()).isEqualTo(sent);                    // every field identical
            assertThat(received.headers().lastHeader("__TypeId__")).isNotNull();
        }
    }
}
