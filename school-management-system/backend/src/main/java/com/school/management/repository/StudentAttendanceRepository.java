package com.school.management.repository;

import com.school.management.entity.StudentAttendance;
import com.school.management.enums.AttendanceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

@Repository
public interface StudentAttendanceRepository extends JpaRepository<StudentAttendance, Long> {

    List<StudentAttendance> findByStudentIdInAndAttendanceDate(Collection<Long> studentIds, LocalDate date);

    @EntityGraph(attributePaths = {"student", "section"})
    List<StudentAttendance> findBySectionIdAndAttendanceDate(Long sectionId, LocalDate date);

    @EntityGraph(attributePaths = {"student", "section"})
    Page<StudentAttendance> findByStudentIdAndAttendanceDateBetween(Long studentId, LocalDate from, LocalDate to,
                                                                    Pageable pageable);

    long countByAttendanceDateAndStatus(LocalDate date, AttendanceStatus status);

    long countByAttendanceDate(LocalDate date);

    /**
     * Aggregation query: one row per student with counts per status.
     * Results map onto the AttendanceCountView interface by alias name.
     */
    @Query("""
            SELECT st.id AS personId, st.rollNumber AS rollNumber,
                   CONCAT(st.firstName, ' ', st.lastName) AS name,
                   SUM(CASE WHEN a.status = com.school.management.enums.AttendanceStatus.PRESENT THEN 1 ELSE 0 END) AS presentCount,
                   SUM(CASE WHEN a.status = com.school.management.enums.AttendanceStatus.ABSENT THEN 1 ELSE 0 END) AS absentCount,
                   SUM(CASE WHEN a.status = com.school.management.enums.AttendanceStatus.LATE THEN 1 ELSE 0 END) AS lateCount,
                   SUM(CASE WHEN a.status = com.school.management.enums.AttendanceStatus.LEAVE THEN 1 ELSE 0 END) AS leaveCount,
                   COUNT(a) AS totalCount
            FROM StudentAttendance a JOIN a.student st
            WHERE a.section.id = :sectionId AND a.attendanceDate BETWEEN :from AND :to
            GROUP BY st.id, st.rollNumber, st.firstName, st.lastName
            ORDER BY st.rollNumber
            """)
    List<AttendanceCountView> monthlyReport(@Param("sectionId") Long sectionId,
                                            @Param("from") LocalDate from,
                                            @Param("to") LocalDate to);
}
