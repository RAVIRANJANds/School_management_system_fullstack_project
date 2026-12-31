package com.school.management.kafka;

/** Topic names: <app>.<domain>.<event>. Dead-letter topics get a ".DLT" suffix. */
public final class KafkaTopics {

    public static final String STUDENT_REGISTERED = "school.student.registered";
    public static final String BOOK_ISSUED = "school.library.book-issued";
    public static final String BOOK_RETURNED = "school.library.book-returned";
    public static final String FEE_PAYMENT_COMPLETED = "school.fee.payment-completed";

    public static final String AUDIT_GROUP = "school-audit-group";
    public static final String NOTIFICATION_GROUP = "school-notification-group";

    private KafkaTopics() {
    }
}
