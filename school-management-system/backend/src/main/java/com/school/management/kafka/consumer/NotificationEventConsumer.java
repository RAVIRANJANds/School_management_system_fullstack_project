package com.school.management.kafka.consumer;

import com.school.management.entity.Notification;
import com.school.management.enums.RecipientType;
import com.school.management.kafka.KafkaTopics;
import com.school.management.kafka.event.*;
import com.school.management.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;

/**
 * Consumer group "school-notification-group": turns events into in-app
 * notifications. In a real system this is where you would send an email or SMS -
 * slow work that the user should NOT wait for, which is why it is asynchronous.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventConsumer {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private final NotificationRepository notificationRepository;

    @KafkaListener(
            topics = {KafkaTopics.STUDENT_REGISTERED, KafkaTopics.BOOK_ISSUED,
                    KafkaTopics.BOOK_RETURNED, KafkaTopics.FEE_PAYMENT_COMPLETED},
            groupId = KafkaTopics.NOTIFICATION_GROUP)
    public void consume(@Payload SchoolEvent event) {
        log.info("[notification] received {} eventId={}", event.eventType(), event.eventId());

        // Pattern-matching switch (Java 21). Because SchoolEvent is sealed, the
        // compiler checks that every event type is handled.
        switch (event) {
            case StudentRegisteredEvent e -> {
                save(e.eventId(), RecipientType.STUDENT, e.studentId(), "Welcome to school!",
                        "Hi " + e.fullName() + ", your admission (" + e.admissionNumber() + ") to "
                                + e.className() + " - " + e.sectionName() + " is confirmed.");
                save(e.eventId(), RecipientType.STAFF, null, "New student registered",
                        e.fullName() + " joined " + e.className() + " - " + e.sectionName() + ".");
            }
            case BookIssuedEvent e -> save(e.eventId(), RecipientType.STUDENT, e.studentId(), "Book issued",
                    "\"" + e.bookTitle() + "\" was issued to you. Please return it by " + e.dueDate().format(DATE) + ".");
            case BookReturnedEvent e -> {
                String fine = e.fineAmount().compareTo(BigDecimal.ZERO) > 0
                        ? " Late by " + e.daysLate() + " day(s): fine " + e.fineAmount() + "."
                        : " Returned on time - thank you!";
                save(e.eventId(), RecipientType.STUDENT, e.studentId(), "Book returned",
                        "\"" + e.bookTitle() + "\" was returned." + fine);
            }
            case FeePaymentCompletedEvent e -> {
                save(e.eventId(), RecipientType.STUDENT, e.studentId(), "Payment received",
                        "We received " + e.amount() + " for " + e.feeDescription() + " (receipt " + e.receiptNumber()
                                + "). Remaining balance: " + e.remainingBalance() + ".");
                save(e.eventId(), RecipientType.STAFF, null, "Fee payment completed",
                        e.studentName() + " paid " + e.amount() + " via " + e.method() + " (" + e.receiptNumber() + ").");
            }
        }
    }

    private void save(String eventId, RecipientType type, Long recipientId, String title, String message) {
        if (notificationRepository.existsByEventIdAndRecipientType(eventId, type)) {
            return; // already processed (duplicate delivery)
        }
        Notification n = new Notification();
        n.setEventId(eventId);
        n.setRecipientType(type);
        n.setRecipientId(recipientId);
        n.setTitle(title);
        n.setMessage(message.length() > 500 ? message.substring(0, 500) : message);
        try {
            notificationRepository.save(n);
        } catch (DataIntegrityViolationException duplicate) {
            log.info("[notification] duplicate eventId={} ignored", eventId);
        }
    }
}
