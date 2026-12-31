package com.school.management.repository;

import com.school.management.entity.StudentBusAllocation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface StudentBusAllocationRepository extends JpaRepository<StudentBusAllocation, Long> {

    boolean existsByStudentIdAndActiveTrue(Long studentId);

    boolean existsByBusIdAndActiveTrue(Long busId);

    long countByBusIdAndActiveTrue(Long busId);

    long countByActiveTrue();

    @EntityGraph(attributePaths = {"student", "bus", "bus.route"})
    Optional<StudentBusAllocation> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"student", "bus", "bus.route"})
    List<StudentBusAllocation> findByStudentIdOrderByStartDateDesc(Long studentId);

    @EntityGraph(attributePaths = {"student", "student.section", "student.section.schoolClass", "bus", "bus.route"})
    List<StudentBusAllocation> findByBusIdAndActiveTrue(Long busId);

    /** One grouped query for a whole page of buses, instead of one COUNT per bus. */
    @Query("""
            SELECT a.bus.id AS busId, COUNT(a) AS total FROM StudentBusAllocation a
            WHERE a.active = true AND a.bus.id IN :busIds
            GROUP BY a.bus.id
            """)
    List<BusOccupancyView> countActiveByBusIds(@Param("busIds") Collection<Long> busIds);

    interface BusOccupancyView {
        Long getBusId();

        Long getTotal();
    }
}
