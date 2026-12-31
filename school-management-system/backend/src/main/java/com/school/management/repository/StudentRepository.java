package com.school.management.repository;

import com.school.management.entity.Student;
import com.school.management.enums.StudentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    boolean existsByAdmissionNumber(String admissionNumber);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    boolean existsBySectionIdAndRollNumber(Long sectionId, Integer rollNumber);

    boolean existsBySectionIdAndRollNumberAndIdNot(Long sectionId, Integer rollNumber, Long id);

    boolean existsByIdAndUserId(Long id, Long userId);

    long countBySectionIdAndStatus(Long sectionId, StudentStatus status);

    long countByStatus(StudentStatus status);

    Optional<Student> findByUserId(Long userId);

    /**
     * @EntityGraph tells Hibernate to load section + class + user in the SAME
     * SQL query (JOINs). Without it, touching student.getSection() later would
     * fire extra queries - the classic "N+1 problem".
     */
    @EntityGraph(attributePaths = {"section", "section.schoolClass", "user"})
    Optional<Student> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"section", "section.schoolClass"})
    List<Student> findBySectionIdAndStatusOrderByRollNumberAsc(Long sectionId, StudentStatus status);

    @EntityGraph(attributePaths = {"section", "section.schoolClass"})
    List<Student> findBySectionSchoolClassIdAndStatus(Long classId, StudentStatus status);

    List<Student> findByIdIn(Collection<Long> ids);

    /**
     * Search with optional filters. Each "(:param IS NULL OR ...)" condition is
     * skipped when the caller passes null, so one query covers every combination.
     */
    @EntityGraph(attributePaths = {"section", "section.schoolClass"})
    @Query("""
            SELECT s FROM Student s
            WHERE (:name IS NULL OR LOWER(CONCAT(s.firstName, ' ', s.lastName)) LIKE LOWER(CONCAT('%', :name, '%')))
              AND (:rollNumber IS NULL OR s.rollNumber = :rollNumber)
              AND (:classId IS NULL OR s.section.schoolClass.id = :classId)
              AND (:sectionId IS NULL OR s.section.id = :sectionId)
              AND (:status IS NULL OR s.status = :status)
            """)
    Page<Student> search(@Param("name") String name,
                         @Param("rollNumber") Integer rollNumber,
                         @Param("classId") Long classId,
                         @Param("sectionId") Long sectionId,
                         @Param("status") StudentStatus status,
                         Pageable pageable);
}
