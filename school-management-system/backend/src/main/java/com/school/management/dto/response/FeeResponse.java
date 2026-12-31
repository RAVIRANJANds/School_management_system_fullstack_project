package com.school.management.dto.response;

import com.school.management.enums.FeeType;
import com.school.management.enums.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record FeeResponse(
        Long id, Long studentId, String studentName, String admissionNumber,
        Long feeStructureId, FeeType feeType, String description,
        BigDecimal amountDue, BigDecimal amountPaid, BigDecimal balance,
        LocalDate dueDate, PaymentStatus status, LocalDateTime createdAt) {
}
