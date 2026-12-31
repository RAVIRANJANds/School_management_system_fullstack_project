package com.school.management.repository;

import com.school.management.entity.FeePayment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface FeePaymentRepository extends JpaRepository<FeePayment, Long> {

    boolean existsByIdAndFeeStudentUserId(Long id, Long userId);

    @EntityGraph(attributePaths = {"fee", "fee.student", "fee.student.section", "fee.student.section.schoolClass"})
    Optional<FeePayment> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"fee", "fee.student"})
    Page<FeePayment> findByFeeStudentId(Long studentId, Pageable pageable);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM FeePayment p WHERE p.paymentDate >= :from AND p.paymentDate < :to")
    BigDecimal sumCollectedBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
