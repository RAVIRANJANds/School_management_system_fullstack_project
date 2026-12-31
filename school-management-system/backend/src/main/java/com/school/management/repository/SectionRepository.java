package com.school.management.repository;

import com.school.management.entity.Section;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SectionRepository extends JpaRepository<Section, Long> {

    boolean existsBySchoolClassIdAndName(Long classId, String name);

    boolean existsBySchoolClassIdAndNameAndIdNot(Long classId, String name, Long id);

    boolean existsByIdAndClassTeacherUserId(Long sectionId, Long userId);

    @EntityGraph(attributePaths = {"schoolClass", "classTeacher"})
    Optional<Section> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"schoolClass", "classTeacher"})
    List<Section> findBySchoolClassIdOrderByNameAsc(Long classId);

    @EntityGraph(attributePaths = {"schoolClass"})
    List<Section> findByClassTeacherId(Long teacherId);
}
