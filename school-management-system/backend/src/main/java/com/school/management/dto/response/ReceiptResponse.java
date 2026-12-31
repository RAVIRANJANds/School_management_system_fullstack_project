package com.school.management.dto.response;

import com.school.management.enums.PaymentMethod;
import com.school.management.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReceiptResponse(
        String schoolName, String receiptNumber, LocalDateTime paymentDate,
        Long studentId, String studentName, String admissionNumber, String className, String sectionName,
        String feeDescription, BigDecimal amountDue, BigDecimal amountPaidNow,
        BigDecimal totalPaid, BigDecimal balance, PaymentStatus feeStatus,
        PaymentMethod method, String transactionRef, String recordedBy) {
}
