package com.school.management.kafka.event;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record FeePaymentCompletedEvent(
        String eventId, String eventType, Instant occurredAt,
        Long paymentId, Long feeId, Long studentId, String studentName, String feeDescription,
        BigDecimal amount, BigDecimal remainingBalance, String feeStatus,
        String receiptNumber, String method) implements SchoolEvent {

    public static final String TYPE = "FEE_PAYMENT_COMPLETED";

    public static FeePaymentCompletedEvent of(Long paymentId, Long feeId, Long studentId, String studentName,
                                              String feeDescription, BigDecimal amount, BigDecimal remainingBalance,
                                              String feeStatus, String receiptNumber, String method) {
        return new FeePaymentCompletedEvent(UUID.randomUUID().toString(), TYPE, Instant.now(),
                paymentId, feeId, studentId, studentName, feeDescription, amount, remainingBalance,
                feeStatus, receiptNumber, method);
    }

    @Override
    public String aggregateType() {
        return "FeePayment";
    }

    @Override
    public String aggregateId() {
        return String.valueOf(paymentId);
    }
}
