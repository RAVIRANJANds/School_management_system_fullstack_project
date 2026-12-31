package com.school.management.service;

import com.school.management.dto.request.*;
import com.school.management.dto.response.*;
import com.school.management.enums.PaymentStatus;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface FeeService {

    FeeStructureResponse createStructure(FeeStructureRequest request);

    List<FeeStructureResponse> getStructures(Long classId);

    FeeStructureResponse updateStructure(Long id, FeeStructureRequest request);

    void deleteStructure(Long id);

    GenerateFeesResponse generateFees(GenerateFeesRequest request);

    FeeResponse createFee(CreateFeeRequest request);

    List<FeeResponse> getStudentFees(Long studentId);

    PageResponse<FeeResponse> search(PaymentStatus status, Long studentId, Pageable pageable);

    FeePaymentResponse recordPayment(PaymentRequest request);

    PageResponse<FeePaymentResponse> getPaymentHistory(Long studentId, Pageable pageable);

    ReceiptResponse getReceipt(Long paymentId);

    int markOverdueFees();
}
