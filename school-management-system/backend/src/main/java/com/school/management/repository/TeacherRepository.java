package com.school.management.repository;

import com.school.management.entity.Teacher;
import com.school.management.enums.EmploymentStatus;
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
public interface TeacherRepository extends JpaRepository<Teacher, Long> {

    boolean existsByEmployeeCode(String employeeCode);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    long countByStatus(EmploymentStatus status);

    Optional<Teacher> findByUserId(Long userId);

    @EntityGraph(attributePaths = "user")
    Optional<Teacher> findWithUserById(Long id);

    List<Teacher> findByIdIn(Collection<Long> ids);

    List<Teacher> findByStatusOrderByFirstNameAsc(EmploymentStatus status);

    @Query("""
            SELECT t FROM Teacher t
            WHERE (:name IS NULL OR LOWER(CONCAT(t.firstName, ' ', t.lastName)) LIKE LOWER(CONCAT('%', :name, '%')))
              AND (:status IS NULL OR t.status = :status)
            """)
    Page<Teacher> search(@Param("name") String name,
                         @Param("status") EmploymentStatus status,
                         Pageable pageable);
}
