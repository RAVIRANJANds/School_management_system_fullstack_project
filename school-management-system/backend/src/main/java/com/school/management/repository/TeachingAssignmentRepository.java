package com.school.management.repository;

import com.school.management.entity.TeachingAssignment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeachingAssignmentRepository extends JpaRepository<TeachingAssignment, Long> {

    boolean existsBySectionIdAndSubjectId(Long sectionId, Long subjectId);

    boolean existsBySectionIdAndTeacherUserId(Long sectionId, Long userId);

    @EntityGraph(attributePaths = {"teacher", "section", "section.schoolClass", "subject"})
    Optional<TeachingAssignment> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"teacher", "section", "section.schoolClass", "subject"})
    List<TeachingAssignment> findByTeacherId(Long teacherId);

    @EntityGraph(attributePaths = {"teacher", "section", "section.schoolClass", "subject"})
    List<TeachingAssignment> findBySectionId(Long sectionId);
}
