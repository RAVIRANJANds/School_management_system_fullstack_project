package com.school.management.dto.response;

import com.school.management.enums.FeeType;

import java.math.BigDecimal;

public record FeeStructureResponse(Long id, Long classId, String className, FeeType feeType,
                                   BigDecimal amount, String academicYear, String description) {
}
