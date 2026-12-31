package com.school.management.controller;

import com.school.management.dto.request.*;
import com.school.management.dto.response.*;
import com.school.management.enums.PaymentStatus;
import com.school.management.service.FeeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Fees")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class FeeController {

    private final FeeService feeService;

    // ------------------------------------------------------------ structures
    @Operation(summary = "Configure a class-wise fee (e.g. Grade 5 tuition for 2026-2027)")
    @PostMapping("/fee-structures")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<FeeStructureResponse>> createStructure(@Valid @RequestBody FeeStructureRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Fee structure created", feeService.createStructure(request)));
    }

    @GetMapping("/fee-structures")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<FeeStructureResponse>>> structures(@RequestParam(required = false) Long classId) {
        return ResponseEntity.ok(ApiResponse.ok(feeService.getStructures(classId)));
    }

    @PutMapping("/fee-structures/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<FeeStructureResponse>> updateStructure(@PathVariable Long id,
                                                                             @Valid @RequestBody FeeStructureRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Fee structure updated", feeService.updateStructure(id, request)));
    }

    @DeleteMapping("/fee-structures/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteStructure(@PathVariable Long id) {
        feeService.deleteStructure(id);
        return ResponseEntity.ok(ApiResponse.message("Fee structure deleted"));
    }

    // ------------------------------------------------------------ student fees
    @Operation(summary = "Create an individual fee for one student")
    @PostMapping("/fees")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<FeeResponse>> createFee(@Valid @RequestBody CreateFeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Fee created", feeService.createFee(request)));
    }

    @Operation(summary = "Generate fee records for every active student of a fee structure's class")
    @PostMapping("/fees/generate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<GenerateFeesResponse>> generate(@Valid @RequestBody GenerateFeesRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Fees generated", feeService.generateFees(request)));
    }

    @Operation(summary = "Search fees, e.g. ?status=PENDING to track pending fees")
    @GetMapping("/fees")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<FeeResponse>>> search(
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(required = false) Long studentId,
            @ParameterObject @PageableDefault(size = 20, sort = "dueDate") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(feeService.search(status, studentId, pageable)));
    }

    @GetMapping("/fees/student/{studentId}")
    @PreAuthorize("hasRole('ADMIN') or @accessGuard.isOwnStudent(#studentId)")
    public ResponseEntity<ApiResponse<List<FeeResponse>>> studentFees(@PathVariable Long studentId) {
        return ResponseEntity.ok(ApiResponse.ok(feeService.getStudentFees(studentId)));
    }

    // ------------------------------------------------------------ payments
    @Operation(summary = "Record a (simulated) payment. Students may pay their own fees")
    @PostMapping("/fees/payments")
    @PreAuthorize("hasRole('ADMIN') or @accessGuard.ownsFee(#request.feeId())")
    public ResponseEntity<ApiResponse<FeePaymentResponse>> pay(@Valid @RequestBody PaymentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Payment recorded", feeService.recordPayment(request)));
    }

    @Operation(summary = "Payment history of a student")
    @GetMapping("/fees/payments/{studentId}")
    @PreAuthorize("hasRole('ADMIN') or @accessGuard.isOwnStudent(#studentId)")
    public ResponseEntity<ApiResponse<PageResponse<FeePaymentResponse>>> history(
            @PathVariable Long studentId,
            @ParameterObject @PageableDefault(size = 20, sort = "paymentDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(feeService.getPaymentHistory(studentId, pageable)));
    }

    @Operation(summary = "Fee receipt for one payment")
    @GetMapping("/fees/payments/receipt/{paymentId}")
    @PreAuthorize("hasRole('ADMIN') or @accessGuard.ownsPayment(#paymentId)")
    public ResponseEntity<ApiResponse<ReceiptResponse>> receipt(@PathVariable Long paymentId) {
        return ResponseEntity.ok(ApiResponse.ok(feeService.getReceipt(paymentId)));
    }
}
