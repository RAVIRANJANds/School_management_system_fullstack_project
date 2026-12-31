package com.school.management.service.impl;

import com.school.management.dto.response.AuditLogResponse;
import com.school.management.dto.response.NotificationResponse;
import com.school.management.dto.response.PageResponse;
import com.school.management.entity.AuditLog;
import com.school.management.entity.Notification;
import com.school.management.entity.Student;
import com.school.management.enums.RecipientType;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.repository.AuditLogRepository;
import com.school.management.repository.NotificationRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.security.SecurityUtils;
import com.school.management.security.UserPrincipal;
import com.school.management.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

/** Read side of what the Kafka consumers produced: notifications and audit logs. */
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final AuditLogRepository auditLogRepository;
    private final StudentRepository studentRepository;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> getMyNotifications(Pageable pageable) {
        UserPrincipal user = SecurityUtils.currentUser().orElseThrow();
        Page<Notification> page;
        if (user.hasRole("STUDENT")) {
            Long studentId = studentRepository.findByUserId(user.getId()).map(Student::getId).orElse(-1L);
            page = notificationRepository.findByRecipientTypeAndRecipientId(RecipientType.STUDENT, studentId, pageable);
        } else {
            page = notificationRepository.findByRecipientType(RecipientType.STAFF, pageable);
        }
        return PageResponse.from(page.map(this::toResponse));
    }

    @Override
    @Transactional
    public NotificationResponse markAsRead(Long id) {
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", id));
        UserPrincipal user = SecurityUtils.currentUser().orElseThrow();
        boolean allowed;
        if (n.getRecipientType() == RecipientType.STUDENT) {
            allowed = user.hasRole("STUDENT") && studentRepository.findByUserId(user.getId())
                    .map(s -> Objects.equals(s.getId(), n.getRecipientId())).orElse(false);
        } else {
            allowed = !user.hasRole("STUDENT");
        }
        if (!allowed) {
            throw new AccessDeniedException("Not your notification");
        }
        n.setRead(true);
        return toResponse(n);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> getAuditLogs(String eventType, Pageable pageable) {
        Page<AuditLog> page = eventType == null || eventType.isBlank()
                ? auditLogRepository.findAll(pageable)
                : auditLogRepository.findByEventType(eventType.trim().toUpperCase(), pageable);
        return PageResponse.from(page.map(a -> new AuditLogResponse(a.getId(), a.getEventId(), a.getEventType(),
                a.getEntityType(), a.getEntityId(), a.getSourceTopic(), a.getDetails(), a.getCreatedAt())));
    }

    private NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(n.getId(), n.getRecipientType(), n.getRecipientId(), n.getTitle(),
                n.getMessage(), n.isRead(), n.getCreatedAt());
    }
}
