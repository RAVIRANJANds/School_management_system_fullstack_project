package com.school.management.service.impl;

import com.school.management.config.SchoolProperties;
import com.school.management.dto.request.PaymentRequest;
import com.school.management.dto.response.FeePaymentResponse;
import com.school.management.entity.Fee;
import com.school.management.entity.FeePayment;
import com.school.management.entity.Student;
import com.school.management.enums.PaymentMethod;
import com.school.management.enums.PaymentStatus;
import com.school.management.exception.BadRequestException;
import com.school.management.exception.BusinessRuleException;
import com.school.management.kafka.KafkaTopics;
import com.school.management.kafka.event.FeePaymentCompletedEvent;
import com.school.management.kafka.producer.OutboxService;
import com.school.management.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.*;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Lives in the impl package so it can call the package-private computeStatus(). */
@ExtendWith(MockitoExtension.class)
class FeeServiceImplTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    @Mock
    private FeeStructureRepository structureRepository;
    @Mock
    private FeeRepository feeRepository;
    @Mock
    private FeePaymentRepository paymentRepository;
    @Mock
    private SchoolClassRepository classRepository;
    @Mock
    private StudentRepository studentRepository;
    @Mock
    private OutboxService outboxService;

    private FeeServiceImpl service;
    private Fee fee;

    @BeforeEach
    void setUp() {
        service = new FeeServiceImpl(structureRepository, feeRepository, paymentRepository, classRepository,
                studentRepository, outboxService, new SchoolProperties("Test School"), CLOCK);
        Student s = new Student();
        s.setId(1L);
        s.setFirstName("Asha");
        s.setLastName("Verma");
        fee = new Fee();
        fee.setId(5L);
        fee.setStudent(s);
        fee.setDescription("TUITION fee 2026-2027");
        fee.setAmountDue(new BigDecimal("12000.00"));
        fee.setAmountPaid(BigDecimal.ZERO);
        fee.setDueDate(TODAY.plusDays(30));
        fee.setStatus(PaymentStatus.PENDING);
    }

    @ParameterizedTest(name = "due={0} paid={1} dueInDays={2} -> {3}")
    @CsvSource({
            "1000, 0,    5,  PENDING",
            "1000, 400,  5,  PARTIALLY_PAID",
            "1000, 1000, 5,  PAID",
            "1000, 0,   -1,  OVERDUE",
            "1000, 400, -1,  OVERDUE",
            "1000, 1000,-1,  PAID"
    })
    void computesStatus(String due, String paid, int dueInDays, PaymentStatus expected) {
        assertThat(FeeServiceImpl.computeStatus(new BigDecimal(due), new BigDecimal(paid),
                TODAY.plusDays(dueInDays), TODAY)).isEqualTo(expected);
    }

    @Test
    void partialPaymentUpdatesBalanceAndWritesOutboxEvent() {
        when(feeRepository.findWithDetailsById(5L)).thenReturn(Optional.of(fee));
        when(paymentRepository.save(any(FeePayment.class))).thenAnswer(inv -> {
            FeePayment p = inv.getArgument(0);
            p.setId(11L);
            return p;
        });

        FeePaymentResponse response = service.recordPayment(
                new PaymentRequest(5L, new BigDecimal("5000.00"), PaymentMethod.UPI, null));

        assertThat(response.feeStatus()).isEqualTo(PaymentStatus.PARTIALLY_PAID);
        assertThat(response.remainingBalance()).isEqualByComparingTo("7000.00");
        assertThat(response.transactionRef()).startsWith("SIM-");
        assertThat(response.receiptNumber()).startsWith("RCPT-20261210-");

        // The event goes to the OUTBOX (same DB transaction), not straight to Kafka
        ArgumentCaptor<FeePaymentCompletedEvent> event = ArgumentCaptor.forClass(FeePaymentCompletedEvent.class);
        verify(outboxService).enqueue(eq(KafkaTopics.FEE_PAYMENT_COMPLETED), event.capture());
        assertThat(event.getValue().amount()).isEqualByComparingTo("5000.00");
        assertThat(event.getValue().paymentId()).isEqualTo(11L);
    }

    @Test
    void rejectsOverpayment() {
        when(feeRepository.findWithDetailsById(5L)).thenReturn(Optional.of(fee));

        assertThatThrownBy(() -> service.recordPayment(
                new PaymentRequest(5L, new BigDecimal("12000.01"), PaymentMethod.CASH, null)))
                .isInstanceOf(BadRequestException.class);
        verifyNoInteractions(outboxService);
    }

    @Test
    void rejectsPaymentOnPaidFee() {
        fee.setStatus(PaymentStatus.PAID);
        when(feeRepository.findWithDetailsById(5L)).thenReturn(Optional.of(fee));

        assertThatThrownBy(() -> service.recordPayment(
                new PaymentRequest(5L, BigDecimal.ONE, PaymentMethod.CASH, null)))
                .isInstanceOf(BusinessRuleException.class);
    }
}
