package com.school.management.kafka.producer;

import com.school.management.kafka.KafkaTopics;
import com.school.management.kafka.event.BookIssuedEvent;
import com.school.management.kafka.event.BookReturnedEvent;
import com.school.management.kafka.event.StudentRegisteredEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Simple publishing strategy: services raise an in-memory Spring event; this
 * class forwards it to Kafka ONLY AFTER the database transaction has committed.
 * So we never announce a student that was rolled back.
 *
 * Remaining weakness (the "dual-write problem"): if the app crashes between the
 * commit and the Kafka send, the event is lost. That is acceptable for audit
 * logs and notifications about students/books. For money (fee payments) we use
 * the transactional outbox instead - see OutboxService / OutboxPublisher.
 */
@Component
@RequiredArgsConstructor
public class AfterCommitEventRelay {

    private final KafkaEventPublisher publisher;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(StudentRegisteredEvent event) {
        publisher.publish(KafkaTopics.STUDENT_REGISTERED, event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(BookIssuedEvent event) {
        publisher.publish(KafkaTopics.BOOK_ISSUED, event);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(BookReturnedEvent event) {
        publisher.publish(KafkaTopics.BOOK_RETURNED, event);
    }
}
