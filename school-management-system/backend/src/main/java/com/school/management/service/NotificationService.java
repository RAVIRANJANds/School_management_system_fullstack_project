package com.school.management.service;

import com.school.management.dto.response.AuditLogResponse;
import com.school.management.dto.response.NotificationResponse;
import com.school.management.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface NotificationService {

    PageResponse<NotificationResponse> getMyNotifications(Pageable pageable);

    NotificationResponse markAsRead(Long id);

    PageResponse<AuditLogResponse> getAuditLogs(String eventType, Pageable pageable);
}
