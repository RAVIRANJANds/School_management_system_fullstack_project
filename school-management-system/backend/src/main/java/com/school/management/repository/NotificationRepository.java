package com.school.management.repository;

import com.school.management.entity.Notification;
import com.school.management.enums.RecipientType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    boolean existsByEventIdAndRecipientType(String eventId, RecipientType recipientType);

    Page<Notification> findByRecipientTypeAndRecipientId(RecipientType type, Long recipientId, Pageable pageable);

    Page<Notification> findByRecipientType(RecipientType type, Pageable pageable);
}
