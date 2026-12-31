package com.school.management.dto.response;

import java.time.LocalDateTime;

public record AuditLogResponse(Long id, String eventId, String eventType, String entityType, String entityId,
                               String sourceTopic, String details, LocalDateTime createdAt) {
}
