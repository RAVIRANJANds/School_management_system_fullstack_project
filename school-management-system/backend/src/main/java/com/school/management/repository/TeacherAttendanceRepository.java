package com.school.management.repository;

import com.school.management.entity.TeacherAttendance;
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
public interface TeacherAttendanceRepository extends JpaRepository<TeacherAttendance, Long> {

    List<TeacherAttendance> findByTeacherIdInAndAttendanceDate(Collection<Long> teacherIds, LocalDate date);

    @EntityGraph(attributePaths = "teacher")
    List<TeacherAttendance> findByAttendanceDate(LocalDate date);

    @EntityGraph(attributePaths = "teacher")
    Page<TeacherAttendance> findByTeacherIdAndAttendanceDateBetween(Long teacherId, LocalDate from, LocalDate to,
                                                                    Pageable pageable);

    long countByAttendanceDateAndStatus(LocalDate date, AttendanceStatus status);

    @Query("""
            SELECT t.id AS personId, CAST(NULL AS Integer) AS rollNumber,
                   CONCAT(t.firstName, ' ', t.lastName) AS name,
                   SUM(CASE WHEN a.status = com.school.management.enums.AttendanceStatus.PRESENT THEN 1 ELSE 0 END) AS presentCount,
                   SUM(CASE WHEN a.status = com.school.management.enums.AttendanceStatus.ABSENT THEN 1 ELSE 0 END) AS absentCount,
                   SUM(CASE WHEN a.status = com.school.management.enums.AttendanceStatus.LATE THEN 1 ELSE 0 END) AS lateCount,
                   SUM(CASE WHEN a.status = com.school.management.enums.AttendanceStatus.LEAVE THEN 1 ELSE 0 END) AS leaveCount,
                   COUNT(a) AS totalCount
            FROM TeacherAttendance a JOIN a.teacher t
            WHERE a.attendanceDate BETWEEN :from AND :to
            GROUP BY t.id, t.firstName, t.lastName
            ORDER BY t.firstName
            """)
    List<AttendanceCountView> monthlyReport(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
