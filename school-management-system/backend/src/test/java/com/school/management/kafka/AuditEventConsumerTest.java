package com.school.management.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.school.management.entity.AuditLog;
import com.school.management.kafka.consumer.AuditEventConsumer;
import com.school.management.kafka.event.BookIssuedEvent;
import com.school.management.repository.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Consumer logic: writes an audit row, and ignores a re-delivered (duplicate) event. */
@ExtendWith(MockitoExtension.class)
class AuditEventConsumerTest {

    @Mock
    AuditLogRepository repository;

    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());

    private final BookIssuedEvent event = BookIssuedEvent.of(3L, 7L, "War and Peace", 1L, "Asha Verma",
            LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 24), "lib1");

    @Test
    void writesAuditLog() throws Exception {
        new AuditEventConsumer(repository, mapper).consume(event, KafkaTopics.BOOK_ISSUED);

        ArgumentCaptor<AuditLog> saved = ArgumentCaptor.forClass(AuditLog.class);
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getEventType()).isEqualTo("BOOK_ISSUED");
        assertThat(saved.getValue().getEntityId()).isEqualTo("3");
        assertThat(saved.getValue().getDetails()).contains("War and Peace");
    }

    @Test
    void ignoresDuplicateDelivery() throws Exception {
        when(repository.existsByEventId(event.eventId())).thenReturn(true);

        new AuditEventConsumer(repository, mapper).consume(event, KafkaTopics.BOOK_ISSUED);

        verify(repository, never()).save(any());
    }
}
