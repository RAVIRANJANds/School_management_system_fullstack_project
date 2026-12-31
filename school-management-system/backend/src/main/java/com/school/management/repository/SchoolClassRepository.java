package com.school.management.repository;

import com.school.management.entity.SchoolClass;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SchoolClassRepository extends JpaRepository<SchoolClass, Long> {

    boolean existsByNameAndAcademicYear(String name, String academicYear);

    boolean existsByNameAndAcademicYearAndIdNot(String name, String academicYear, Long id);

    /** JOIN FETCH loads classes, their sections (+class teacher) and subjects in one query. */
    @Query("""
            SELECT DISTINCT c FROM SchoolClass c
            LEFT JOIN FETCH c.sections s
            LEFT JOIN FETCH s.classTeacher
            LEFT JOIN FETCH c.subjects
            ORDER BY c.gradeLevel, c.name
            """)
    List<SchoolClass> findAllWithDetails();

    @Query("""
            SELECT c FROM SchoolClass c
            LEFT JOIN FETCH c.sections s
            LEFT JOIN FETCH s.classTeacher
            LEFT JOIN FETCH c.subjects
            WHERE c.id = :id
            """)
    Optional<SchoolClass> findWithDetailsById(@Param("id") Long id);
}
