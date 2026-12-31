package com.school.management.repository;

import com.school.management.entity.TimetableSlot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

@Repository
public interface TimetableSlotRepository extends JpaRepository<TimetableSlot, Long> {

    @Query("""
            SELECT t FROM TimetableSlot t
            JOIN FETCH t.assignment a
            JOIN FETCH a.teacher
            JOIN FETCH a.subject
            JOIN FETCH a.section s
            JOIN FETCH s.schoolClass
            WHERE a.teacher.id = :teacherId
            """)
    List<TimetableSlot> findByTeacherId(@Param("teacherId") Long teacherId);

    @Query("""
            SELECT t FROM TimetableSlot t
            JOIN FETCH t.assignment a
            JOIN FETCH a.teacher
            JOIN FETCH a.subject
            JOIN FETCH a.section s
            JOIN FETCH s.schoolClass
            WHERE a.section.id = :sectionId
            """)
    List<TimetableSlot> findBySectionId(@Param("sectionId") Long sectionId);

    /** Two time ranges overlap when each one starts before the other one ends. */
    @Query("""
            SELECT COUNT(t) > 0 FROM TimetableSlot t
            WHERE t.assignment.teacher.id = :teacherId AND t.dayOfWeek = :day
              AND t.startTime < :endTime AND t.endTime > :startTime
            """)
    boolean teacherHasOverlap(@Param("teacherId") Long teacherId, @Param("day") DayOfWeek day,
                              @Param("startTime") LocalTime startTime, @Param("endTime") LocalTime endTime);

    @Query("""
            SELECT COUNT(t) > 0 FROM TimetableSlot t
            WHERE t.assignment.section.id = :sectionId AND t.dayOfWeek = :day
              AND t.startTime < :endTime AND t.endTime > :startTime
            """)
    boolean sectionHasOverlap(@Param("sectionId") Long sectionId, @Param("day") DayOfWeek day,
                              @Param("startTime") LocalTime startTime, @Param("endTime") LocalTime endTime);
}
