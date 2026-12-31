package com.school.management.mapper;

import com.school.management.dto.response.FeePaymentResponse;
import com.school.management.dto.response.FeeResponse;
import com.school.management.dto.response.FeeStructureResponse;
import com.school.management.entity.Fee;
import com.school.management.entity.FeePayment;
import com.school.management.entity.FeeStructure;

public final class FeeMapper {

    private FeeMapper() {
    }

    public static FeeStructureResponse toResponse(FeeStructure f) {
        return new FeeStructureResponse(f.getId(), f.getSchoolClass().getId(), f.getSchoolClass().getName(),
                f.getFeeType(), f.getAmount(), f.getAcademicYear(), f.getDescription());
    }

    public static FeeResponse toResponse(Fee f) {
        FeeStructure fs = f.getFeeStructure();
        return new FeeResponse(f.getId(), f.getStudent().getId(), f.getStudent().getFullName(),
                f.getStudent().getAdmissionNumber(),
                fs != null ? fs.getId() : null, fs != null ? fs.getFeeType() : null,
                f.getDescription(), f.getAmountDue(), f.getAmountPaid(), f.getBalance(),
                f.getDueDate(), f.getStatus(), f.getCreatedAt());
    }

    public static FeePaymentResponse toResponse(FeePayment p) {
        Fee fee = p.getFee();
        return new FeePaymentResponse(p.getId(), fee.getId(), fee.getDescription(),
                fee.getStudent().getId(), fee.getStudent().getFullName(),
                p.getAmount(), p.getPaymentDate(), p.getMethod(), p.getTransactionRef(), p.getReceiptNumber(),
                p.getRecordedBy(), p.getRemarks(), fee.getStatus(), fee.getBalance());
    }
}
