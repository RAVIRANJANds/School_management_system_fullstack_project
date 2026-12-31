package com.school.management.dto.response;

import com.school.management.enums.PaymentMethod;
import com.school.management.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record FeePaymentResponse(
        Long id, Long feeId, String feeDescription, Long studentId, String studentName,
        BigDecimal amount, LocalDateTime paymentDate, PaymentMethod method,
        String transactionRef, String receiptNumber, String recordedBy, String remarks,
        PaymentStatus feeStatus, BigDecimal remainingBalance) {
}
