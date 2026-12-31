package com.school.management.service.impl;

import com.school.management.config.SchoolProperties;
import com.school.management.dto.request.*;
import com.school.management.dto.response.*;
import com.school.management.entity.*;
import com.school.management.enums.PaymentStatus;
import com.school.management.enums.StudentStatus;
import com.school.management.exception.BadRequestException;
import com.school.management.exception.BusinessRuleException;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.kafka.KafkaTopics;
import com.school.management.kafka.event.FeePaymentCompletedEvent;
import com.school.management.kafka.producer.OutboxService;
import com.school.management.mapper.FeeMapper;
import com.school.management.repository.*;
import com.school.management.security.SecurityUtils;
import com.school.management.service.FeeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Fees use a SIMULATED payment workflow: no real gateway is called. We
 * generate a fake transaction reference and treat every payment as successful.
 * Plugging in a real gateway later only changes recordPayment().
 *
 * Fee balances are never cached: money must always come straight from MySQL.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FeeServiceImpl implements FeeService {

    private static final DateTimeFormatter RECEIPT_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final FeeStructureRepository structureRepository;
    private final FeeRepository feeRepository;
    private final FeePaymentRepository paymentRepository;
    private final SchoolClassRepository classRepository;
    private final StudentRepository studentRepository;
    private final OutboxService outboxService;
    private final SchoolProperties schoolProperties;
    private final Clock clock;

    // ================================================================ structures

    @Override
    @Transactional
    public FeeStructureResponse createStructure(FeeStructureRequest request) {
        SchoolClass schoolClass = classRepository.findById(request.classId())
                .orElseThrow(() -> new ResourceNotFoundException("Class", request.classId()));
        if (structureRepository.existsBySchoolClassIdAndFeeTypeAndAcademicYear(
                request.classId(), request.feeType(), request.academicYear())) {
            throw new DuplicateResourceException(request.feeType() + " fee for " + schoolClass.getName() + " "
                    + request.academicYear() + " already exists");
        }
        FeeStructure fs = new FeeStructure();
        fs.setSchoolClass(schoolClass);
        fs.setFeeType(request.feeType());
        fs.setAmount(request.amount());
        fs.setAcademicYear(request.academicYear());
        fs.setDescription(request.description());
        return FeeMapper.toResponse(structureRepository.save(fs));
    }

    @Override
    @Transactional(readOnly = true)
    public List<FeeStructureResponse> getStructures(Long classId) {
        List<FeeStructure> list = classId != null
                ? structureRepository.findBySchoolClassIdOrderByFeeTypeAsc(classId)
                : structureRepository.findAllByOrderByAcademicYearDescFeeTypeAsc();
        return list.stream().map(FeeMapper::toResponse).toList();
    }

    /** Changing a structure affects only fees generated AFTER the change. */
    @Override
    @Transactional
    public FeeStructureResponse updateStructure(Long id, FeeStructureRequest request) {
        FeeStructure fs = structureRepository.findWithClassById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fee structure", id));
        if (!fs.getSchoolClass().getId().equals(request.classId()) || fs.getFeeType() != request.feeType()
                || !fs.getAcademicYear().equals(request.academicYear())) {
            throw new BadRequestException("Class, fee type and academic year cannot be changed - create a new structure");
        }
        fs.setAmount(request.amount());
        fs.setDescription(request.description());
        return FeeMapper.toResponse(fs);
    }

    @Override
    @Transactional
    public void deleteStructure(Long id) {
        FeeStructure fs = structureRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Fee structure", id));
        structureRepository.delete(fs);
        structureRepository.flush(); // fees were generated from it -> 409
    }

    // ================================================================ student fees

    @Override
    @Transactional
    public GenerateFeesResponse generateFees(GenerateFeesRequest request) {
        FeeStructure fs = structureRepository.findWithClassById(request.feeStructureId())
                .orElseThrow(() -> new ResourceNotFoundException("Fee structure", request.feeStructureId()));
        List<Student> students = studentRepository.findBySectionSchoolClassIdAndStatus(
                fs.getSchoolClass().getId(), StudentStatus.ACTIVE);

        LocalDate today = LocalDate.now(clock);
        List<Fee> toCreate = new ArrayList<>();
        int skipped = 0;
        for (Student student : students) {
            if (feeRepository.existsByStudentIdAndFeeStructureId(student.getId(), fs.getId())) {
                skipped++;
                continue;
            }
            Fee fee = new Fee();
            fee.setStudent(student);
            fee.setFeeStructure(fs);
            fee.setDescription(fs.getFeeType() + " fee " + fs.getAcademicYear());
            fee.setAmountDue(fs.getAmount());
            fee.setAmountPaid(BigDecimal.ZERO);
            fee.setDueDate(request.dueDate());
            fee.setStatus(computeStatus(fs.getAmount(), BigDecimal.ZERO, request.dueDate(), today));
            toCreate.add(fee);
        }
        feeRepository.saveAll(toCreate); // batched INSERTs (see hibernate.jdbc.batch_size)
        log.info("Generated {} fee records from structure {} ({} skipped)", toCreate.size(), fs.getId(), skipped);
        return new GenerateFeesResponse(fs.getId(), toCreate.size(), skipped);
    }

    @Override
    @Transactional
    public FeeResponse createFee(CreateFeeRequest request) {
        Student student = studentRepository.findById(request.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student", request.studentId()));
        Fee fee = new Fee();
        fee.setStudent(student);
        fee.setDescription(request.description().trim());
        fee.setAmountDue(request.amount());
        fee.setAmountPaid(BigDecimal.ZERO);
        fee.setDueDate(request.dueDate());
        fee.setStatus(computeStatus(request.amount(), BigDecimal.ZERO, request.dueDate(), LocalDate.now(clock)));
        return FeeMapper.toResponse(feeRepository.save(fee));
    }

    @Override
    @Transactional(readOnly = true)
    public List<FeeResponse> getStudentFees(Long studentId) {
        if (!studentRepository.existsById(studentId)) {
            throw new ResourceNotFoundException("Student", studentId);
        }
        return feeRepository.findByStudentIdOrderByDueDateAsc(studentId).stream().map(FeeMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<FeeResponse> search(PaymentStatus status, Long studentId, Pageable pageable) {
        return PageResponse.from(feeRepository.search(status, studentId, pageable).map(FeeMapper::toResponse));
    }

    // ================================================================ payments

    /**
     * One transaction does three things - all or nothing:
     *  1. update the fee balance + status (protected by @Version optimistic locking)
     *  2. insert the payment row
     *  3. insert the FEE_PAYMENT_COMPLETED event into the OUTBOX table
     * Kafka is NOT called here. OutboxPublisher sends the event a few seconds later.
     */
    @Override
    @Transactional
    public FeePaymentResponse recordPayment(PaymentRequest request) {
        Fee fee = feeRepository.findWithDetailsById(request.feeId())
                .orElseThrow(() -> new ResourceNotFoundException("Fee", request.feeId()));
        if (fee.getStatus() == PaymentStatus.PAID) {
            throw new BusinessRuleException("This fee is already fully paid");
        }
        BigDecimal balance = fee.getBalance();
        if (request.amount().compareTo(balance) > 0) {
            throw new BadRequestException("Payment " + request.amount() + " exceeds the outstanding balance " + balance);
        }

        // --- simulated gateway: always succeeds and returns a reference ---
        LocalDateTime now = LocalDateTime.now(clock);
        String transactionRef = "SIM-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        String receiptNumber = "RCPT-" + now.format(RECEIPT_DATE) + "-"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();

        fee.setAmountPaid(fee.getAmountPaid().add(request.amount()));
        fee.setStatus(computeStatus(fee.getAmountDue(), fee.getAmountPaid(), fee.getDueDate(), now.toLocalDate()));

        FeePayment payment = new FeePayment();
        payment.setFee(fee);
        payment.setAmount(request.amount());
        payment.setPaymentDate(now);
        payment.setMethod(request.method());
        payment.setTransactionRef(transactionRef);
        payment.setReceiptNumber(receiptNumber);
        payment.setRecordedBy(SecurityUtils.currentUsername());
        payment.setRemarks(request.remarks());
        FeePayment saved = paymentRepository.save(payment);
        feeRepository.flush(); // runs the @Version check now -> 409 if a parallel payment won

        outboxService.enqueue(KafkaTopics.FEE_PAYMENT_COMPLETED, FeePaymentCompletedEvent.of(
                saved.getId(), fee.getId(), fee.getStudent().getId(), fee.getStudent().getFullName(),
                fee.getDescription(), saved.getAmount(), fee.getBalance(), fee.getStatus().name(),
                receiptNumber, request.method().name()));

        log.info("Payment {} of {} recorded for fee {} -> status {}", receiptNumber, request.amount(),
                fee.getId(), fee.getStatus());
        return FeeMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<FeePaymentResponse> getPaymentHistory(Long studentId, Pageable pageable) {
        if (!studentRepository.existsById(studentId)) {
            throw new ResourceNotFoundException("Student", studentId);
        }
        return PageResponse.from(paymentRepository.findByFeeStudentId(studentId, pageable).map(FeeMapper::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public ReceiptResponse getReceipt(Long paymentId) {
        FeePayment p = paymentRepository.findWithDetailsById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment", paymentId));
        Fee fee = p.getFee();
        Student s = fee.getStudent();
        return new ReceiptResponse(schoolProperties.name(), p.getReceiptNumber(), p.getPaymentDate(),
                s.getId(), s.getFullName(), s.getAdmissionNumber(),
                s.getSection().getSchoolClass().getName(), s.getSection().getName(),
                fee.getDescription(), fee.getAmountDue(), p.getAmount(), fee.getAmountPaid(), fee.getBalance(),
                fee.getStatus(), p.getMethod(), p.getTransactionRef(), p.getRecordedBy());
    }

    @Override
    @Transactional
    public int markOverdueFees() {
        int updated = feeRepository.markOverdue(EnumSet.of(PaymentStatus.PENDING, PaymentStatus.PARTIALLY_PAID),
                LocalDate.now(clock), LocalDateTime.now(clock));
        log.info("Marked {} fee(s) as OVERDUE", updated);
        return updated;
    }

    /**
     * Status rules (kept in one place so they are easy to test):
     *  fully paid             -> PAID
     *  not paid & past due    -> OVERDUE
     *  partly paid            -> PARTIALLY_PAID
     *  nothing paid yet       -> PENDING
     */
    static PaymentStatus computeStatus(BigDecimal amountDue, BigDecimal amountPaid, LocalDate dueDate, LocalDate today) {
        if (amountPaid.compareTo(amountDue) >= 0) {
            return PaymentStatus.PAID;
        }
        if (dueDate.isBefore(today)) {
            return PaymentStatus.OVERDUE;
        }
        return amountPaid.signum() > 0 ? PaymentStatus.PARTIALLY_PAID : PaymentStatus.PENDING;
    }
}
