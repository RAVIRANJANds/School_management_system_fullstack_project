package com.school.management.kafka.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record BookReturnedEvent(
        String eventId, String eventType, Instant occurredAt,
        Long issueId, Long bookId, String bookTitle, Long studentId, String studentName,
        LocalDate dueDate, LocalDate returnDate, long daysLate, BigDecimal fineAmount) implements SchoolEvent {

    public static final String TYPE = "BOOK_RETURNED";

    public static BookReturnedEvent of(Long issueId, Long bookId, String bookTitle, Long studentId, String studentName,
                                       LocalDate dueDate, LocalDate returnDate, long daysLate, BigDecimal fineAmount) {
        return new BookReturnedEvent(UUID.randomUUID().toString(), TYPE, Instant.now(),
                issueId, bookId, bookTitle, studentId, studentName, dueDate, returnDate, daysLate, fineAmount);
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
