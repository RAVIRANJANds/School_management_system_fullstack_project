package com.school.management.kafka.event;

import java.time.Instant;
import java.util.UUID;

public record StudentRegisteredEvent(
        String eventId, String eventType, Instant occurredAt,
        Long studentId, String admissionNumber, String fullName, String email,
        Long sectionId, String className, String sectionName) implements SchoolEvent {

    public static final String TYPE = "STUDENT_REGISTERED";

    public static StudentRegisteredEvent of(Long studentId, String admissionNumber, String fullName, String email,
                                            Long sectionId, String className, String sectionName) {
        return new StudentRegisteredEvent(UUID.randomUUID().toString(), TYPE, Instant.now(),
                studentId, admissionNumber, fullName, email, sectionId, className, sectionName);
    }

    @Override
    public String aggregateType() {
        return "Student";
    }

    @Override
    public String aggregateId() {
        return String.valueOf(studentId);
    }
}
