package com.school.management.service.impl;

import com.school.management.config.LibraryProperties;
import com.school.management.dto.request.IssueBookRequest;
import com.school.management.dto.request.ReturnBookRequest;
import com.school.management.dto.response.BookIssueResponse;
import com.school.management.dto.response.PageResponse;
import com.school.management.entity.Book;
import com.school.management.entity.BookIssue;
import com.school.management.entity.Student;
import com.school.management.enums.IssueStatus;
import com.school.management.enums.StudentStatus;
import com.school.management.exception.BusinessRuleException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.kafka.event.BookIssuedEvent;
import com.school.management.kafka.event.BookReturnedEvent;
import com.school.management.mapper.LibraryMapper;
import com.school.management.redis.CacheNames;
import com.school.management.repository.BookIssueRepository;
import com.school.management.repository.BookRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.security.SecurityUtils;
import com.school.management.service.FineCalculator;
import com.school.management.service.LibraryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Issue / return logic. All business rules run SYNCHRONOUSLY inside one
 * transaction so the librarian gets an immediate, correct answer.
 * Kafka is only told afterwards ("a book was issued") for audit/notifications.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LibraryServiceImpl implements LibraryService {

    private final BookRepository bookRepository;
    private final BookIssueRepository issueRepository;
    private final StudentRepository studentRepository;
    private final FineCalculator fineCalculator;
    private final LibraryProperties libraryProperties;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;
    private final CacheManager cacheManager;

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.BOOKS, key = "#request.bookId()")
    public BookIssueResponse issueBook(IssueBookRequest request) {
        Student student = studentRepository.findById(request.studentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student", request.studentId()));
        if (student.getStatus() != StudentStatus.ACTIVE) {
            throw new BusinessRuleException("Only ACTIVE students can borrow books");
        }
        if (!bookRepository.existsById(request.bookId())) {
            throw new ResourceNotFoundException("Book", request.bookId());
        }
        // Rule: the same book cannot be issued again while the previous issue is active
        if (issueRepository.existsByStudentIdAndBookIdAndStatus(student.getId(), request.bookId(), IssueStatus.ISSUED)) {
            throw new BusinessRuleException("This student already has an active issue of this book");
        }
        long active = issueRepository.countByStudentIdAndStatus(student.getId(), IssueStatus.ISSUED);
        if (active >= libraryProperties.maxActiveIssuesPerStudent()) {
            throw new BusinessRuleException("Borrowing limit reached (" + libraryProperties.maxActiveIssuesPerStudent()
                    + " books). Return a book first");
        }
        // Rule: no copies -> no issue. Check-and-decrement happens atomically in SQL.
        int updated = bookRepository.decrementAvailableCopies(request.bookId(), LocalDateTime.now(clock));
        if (updated == 0) {
            throw new BusinessRuleException("No copies of this book are currently available");
        }
        Book book = bookRepository.findById(request.bookId()).orElseThrow();

        LocalDate today = LocalDate.now(clock);
        int loanDays = request.loanDays() != null ? request.loanDays() : libraryProperties.loanDays();
        BookIssue issue = new BookIssue();
        issue.setBook(book);
        issue.setStudent(student);
        issue.setIssueDate(today);
        issue.setDueDate(today.plusDays(loanDays));
        issue.setStatus(IssueStatus.ISSUED);
        issue.setFineAmount(BigDecimal.ZERO);
        issue.setIssuedBy(SecurityUtils.currentUsername());
        BookIssue saved = issueRepository.save(issue);
        log.info("Issued book {} to student {} (issue id {}), due {}", book.getId(), student.getId(),
                saved.getId(), saved.getDueDate());

        eventPublisher.publishEvent(BookIssuedEvent.of(saved.getId(), book.getId(), book.getTitle(),
                student.getId(), student.getFullName(), saved.getIssueDate(), saved.getDueDate(), saved.getIssuedBy()));
        return LibraryMapper.toResponse(saved, today);
    }

    @Override
    @Transactional
    public BookIssueResponse returnBook(ReturnBookRequest request) {
        BookIssue issue = issueRepository.findWithDetailsById(request.issueId())
                .orElseThrow(() -> new ResourceNotFoundException("Book issue", request.issueId()));
        if (issue.getStatus() == IssueStatus.RETURNED) {
            throw new BusinessRuleException("This book was already returned on " + issue.getReturnDate());
        }
        LocalDate today = LocalDate.now(clock);
        BigDecimal fine = fineCalculator.calculate(issue.getDueDate(), today); // late returns -> automatic fine

        issue.setStatus(IssueStatus.RETURNED);
        issue.setReturnDate(today);
        issue.setFineAmount(fine);
        issue.setReturnedTo(SecurityUtils.currentUsername());

        // Rule: returning a book makes one more copy available
        bookRepository.incrementAvailableCopies(issue.getBook().getId(), LocalDateTime.now(clock));
        evictBook(issue.getBook().getId());

        long daysLate = fineCalculator.daysLate(issue.getDueDate(), today);
        log.info("Returned issue {} ({} day(s) late, fine {})", issue.getId(), daysLate, fine);
        eventPublisher.publishEvent(BookReturnedEvent.of(issue.getId(), issue.getBook().getId(),
                issue.getBook().getTitle(), issue.getStudent().getId(), issue.getStudent().getFullName(),
                issue.getDueDate(), today, daysLate, fine));
        return LibraryMapper.toResponse(issue, today);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<BookIssueResponse> getStudentHistory(Long studentId, Pageable pageable) {
        if (!studentRepository.existsById(studentId)) {
            throw new ResourceNotFoundException("Student", studentId);
        }
        LocalDate today = LocalDate.now(clock);
        return PageResponse.from(issueRepository.findByStudentId(studentId, pageable)
                .map(i -> LibraryMapper.toResponse(i, today)));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<BookIssueResponse> getActiveIssues(boolean overdueOnly, Pageable pageable) {
        LocalDate today = LocalDate.now(clock);
        var page = overdueOnly
                ? issueRepository.findByStatusAndDueDateBefore(IssueStatus.ISSUED, today, pageable)
                : issueRepository.findByStatus(IssueStatus.ISSUED, pageable);
        return PageResponse.from(page.map(i -> LibraryMapper.toResponse(i, today)));
    }

    /**
     * The book id is only known after loading the issue, so @CacheEvict(key=...)
     * cannot be used on returnBook(). We evict through the CacheManager instead.
     * (Calling a @CacheEvict method on "this" would NOT work: annotations only
     * apply when the call goes through the Spring proxy.)
     * The cache manager is transaction-aware, so the eviction happens after commit.
     */
    private void evictBook(Long bookId) {
        Cache cache = cacheManager.getCache(CacheNames.BOOKS);
        if (cache != null) {
            cache.evict(bookId);
        }
    }
}
