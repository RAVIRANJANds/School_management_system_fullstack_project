package com.school.management.repository;

import com.school.management.entity.BookIssue;
import com.school.management.enums.IssueStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface BookIssueRepository extends JpaRepository<BookIssue, Long> {

    boolean existsByStudentIdAndBookIdAndStatus(Long studentId, Long bookId, IssueStatus status);

    boolean existsByBookIdAndStatus(Long bookId, IssueStatus status);

    long countByStudentIdAndStatus(Long studentId, IssueStatus status);

    long countByStatus(IssueStatus status);

    long countByStatusAndDueDateBefore(IssueStatus status, LocalDate date);

    @EntityGraph(attributePaths = {"book", "student"})
    Optional<BookIssue> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"book", "student"})
    Page<BookIssue> findByStudentId(Long studentId, Pageable pageable);

    @EntityGraph(attributePaths = {"book", "student"})
    Page<BookIssue> findByStatus(IssueStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"book", "student"})
    Page<BookIssue> findByStatusAndDueDateBefore(IssueStatus status, LocalDate date, Pageable pageable);
}
