package com.school.management.dto.response;

import com.school.management.enums.RecipientType;

import java.time.LocalDateTime;

public record NotificationResponse(Long id, RecipientType recipientType, Long recipientId, String title,
                                   String message, boolean read, LocalDateTime createdAt) {
}
