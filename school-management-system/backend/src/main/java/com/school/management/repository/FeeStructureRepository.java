package com.school.management.repository;

import com.school.management.entity.FeeStructure;
import com.school.management.enums.FeeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FeeStructureRepository extends JpaRepository<FeeStructure, Long> {

    boolean existsBySchoolClassIdAndFeeTypeAndAcademicYear(Long classId, FeeType feeType, String academicYear);

    @EntityGraph(attributePaths = "schoolClass")
    Optional<FeeStructure> findWithClassById(Long id);

    @EntityGraph(attributePaths = "schoolClass")
    List<FeeStructure> findBySchoolClassIdOrderByFeeTypeAsc(Long classId);

    @EntityGraph(attributePaths = "schoolClass")
    List<FeeStructure> findAllByOrderByAcademicYearDescFeeTypeAsc();
}
