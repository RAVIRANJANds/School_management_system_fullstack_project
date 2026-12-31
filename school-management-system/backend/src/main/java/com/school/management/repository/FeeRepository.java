package com.school.management.repository;

import com.school.management.entity.Fee;
import com.school.management.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface FeeRepository extends JpaRepository<Fee, Long> {

    boolean existsByStudentIdAndFeeStructureId(Long studentId, Long feeStructureId);

    boolean existsByIdAndStudentUserId(Long id, Long userId);

    @EntityGraph(attributePaths = {"student", "feeStructure"})
    Optional<Fee> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"student", "feeStructure"})
    List<Fee> findByStudentIdOrderByDueDateAsc(Long studentId);

    @EntityGraph(attributePaths = {"student", "feeStructure"})
    @Query("""
            SELECT f FROM Fee f
            WHERE (:status IS NULL OR f.status = :status)
              AND (:studentId IS NULL OR f.student.id = :studentId)
            """)
    Page<Fee> search(@Param("status") PaymentStatus status, @Param("studentId") Long studentId, Pageable pageable);

    /** Bulk status change used by the nightly scheduler. */
    @Modifying
    @Query("""
            UPDATE Fee f SET f.status = com.school.management.enums.PaymentStatus.OVERDUE,
                             f.version = f.version + 1, f.updatedAt = :now
            WHERE f.status IN :statuses AND f.dueDate < :today
            """)
    int markOverdue(@Param("statuses") Collection<PaymentStatus> statuses,
                    @Param("today") LocalDate today,
                    @Param("now") java.time.LocalDateTime now);

    @Query("""
            SELECT COALESCE(SUM(f.amountDue - f.amountPaid), 0) FROM Fee f
            WHERE f.status <> com.school.management.enums.PaymentStatus.PAID
            """)
    BigDecimal sumOutstanding();

    long countByStatus(PaymentStatus status);
}
