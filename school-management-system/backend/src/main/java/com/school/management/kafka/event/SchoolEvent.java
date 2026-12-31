package com.school.management.kafka.event;

import java.time.Instant;

/**
 * Common contract of every event we publish.
 *
 * "sealed ... permits" (Java 17+) lists every allowed implementation, so a
 * switch over SchoolEvent can be checked for completeness by the compiler.
 *
 * eventId is a UUID: consumers use it to detect duplicates (idempotency),
 * because Kafka guarantees "at least once" delivery - a message may arrive twice.
 */
public sealed interface SchoolEvent
        permits StudentRegisteredEvent, BookIssuedEvent, BookReturnedEvent, FeePaymentCompletedEvent {

    String eventId();

    String eventType();

    Instant occurredAt();

    /** e.g. "Student", "BookIssue", "FeePayment" */
    String aggregateType();

    /** Id of the record the event is about - also used as the Kafka message key. */
    String aggregateId();
}
