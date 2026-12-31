package com.school.management.kafka.event;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record BookIssuedEvent(
        String eventId, String eventType, Instant occurredAt,
        Long issueId, Long bookId, String bookTitle, Long studentId, String studentName,
        LocalDate issueDate, LocalDate dueDate, String issuedBy) implements SchoolEvent {

    public static final String TYPE = "BOOK_ISSUED";

    public static BookIssuedEvent of(Long issueId, Long bookId, String bookTitle, Long studentId, String studentName,
                                     LocalDate issueDate, LocalDate dueDate, String issuedBy) {
        return new BookIssuedEvent(UUID.randomUUID().toString(), TYPE, Instant.now(),
                issueId, bookId, bookTitle, studentId, studentName, issueDate, dueDate, issuedBy);
    }

    @Override
    public String aggregateType() {
        return "BookIssue";
    }

    @Override
    public String aggregateId() {
        return String.valueOf(issueId);
    }
}
