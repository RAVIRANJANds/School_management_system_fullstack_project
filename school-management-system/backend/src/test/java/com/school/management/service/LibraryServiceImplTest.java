package com.school.management.service;

import com.school.management.config.LibraryProperties;
import com.school.management.dto.request.IssueBookRequest;
import com.school.management.dto.request.ReturnBookRequest;
import com.school.management.dto.response.BookIssueResponse;
import com.school.management.entity.Book;
import com.school.management.entity.BookIssue;
import com.school.management.entity.Student;
import com.school.management.enums.IssueStatus;
import com.school.management.enums.StudentStatus;
import com.school.management.exception.BusinessRuleException;
import com.school.management.kafka.event.BookReturnedEvent;
import com.school.management.repository.BookIssueRepository;
import com.school.management.repository.BookRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.service.impl.LibraryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.*;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LibraryServiceImplTest {

    /** A FIXED clock makes "today" predictable: 2026-12-10. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-10T10:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 10);

    @Mock
    private BookRepository bookRepository;
    @Mock
    private BookIssueRepository issueRepository;
    @Mock
    private StudentRepository studentRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private LibraryServiceImpl service;
    private Student student;
    private Book book;

    @BeforeEach
    void setUp() {
        LibraryProperties props = new LibraryProperties(new BigDecimal("5.00"), 14, 3);
        CacheManager cacheManager = new ConcurrentMapCacheManager();
        service = new LibraryServiceImpl(bookRepository, issueRepository, studentRepository,
                new FineCalculator(props), props, eventPublisher, CLOCK, cacheManager);

        student = new Student();
        student.setId(1L);
        student.setFirstName("Asha");
        student.setLastName("Verma");
        student.setStatus(StudentStatus.ACTIVE);

        book = new Book();
        book.setId(7L);
        book.setTitle("War and Peace");
        book.setTotalCopies(2);
        book.setAvailableCopies(1);
    }

    @Test
    void issuesBookWhenCopyAvailable() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(bookRepository.existsById(7L)).thenReturn(true);
        when(bookRepository.decrementAvailableCopies(eq(7L), any())).thenReturn(1);
        when(bookRepository.findById(7L)).thenReturn(Optional.of(book));
        when(issueRepository.save(any(BookIssue.class))).thenAnswer(inv -> inv.getArgument(0));

        BookIssueResponse response = service.issueBook(new IssueBookRequest(7L, 1L, null));

        assertThat(response.issueDate()).isEqualTo(TODAY);
        assertThat(response.dueDate()).isEqualTo(TODAY.plusDays(14));
        assertThat(response.status()).isEqualTo(IssueStatus.ISSUED);
    }

    @Test
    void cannotIssueWhenNoCopiesAvailable() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(bookRepository.existsById(7L)).thenReturn(true);
        when(bookRepository.decrementAvailableCopies(eq(7L), any())).thenReturn(0); // 0 rows updated

        assertThatThrownBy(() -> service.issueBook(new IssueBookRequest(7L, 1L, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("No copies");
        verify(issueRepository, never()).save(any());
    }

    @Test
    void cannotIssueSameBookTwiceWhileActive() {
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));
        when(bookRepository.existsById(7L)).thenReturn(true);
        when(issueRepository.existsByStudentIdAndBookIdAndStatus(1L, 7L, IssueStatus.ISSUED)).thenReturn(true);

        assertThatThrownBy(() -> service.issueBook(new IssueBookRequest(7L, 1L, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already has an active issue");
        verify(bookRepository, never()).decrementAvailableCopies(any(), any());
    }

    @Test
    void lateReturnCalculatesFineAndRestoresAvailability() {
        BookIssue issue = new BookIssue();
        issue.setId(3L);
        issue.setBook(book);
        issue.setStudent(student);
        issue.setIssueDate(TODAY.minusDays(20));
        issue.setDueDate(TODAY.minusDays(6));      // 6 days late
        issue.setStatus(IssueStatus.ISSUED);
        when(issueRepository.findWithDetailsById(3L)).thenReturn(Optional.of(issue));

        BookIssueResponse response = service.returnBook(new ReturnBookRequest(3L));

        assertThat(response.status()).isEqualTo(IssueStatus.RETURNED);
        assertThat(response.returnDate()).isEqualTo(TODAY);
        assertThat(response.fineAmount()).isEqualByComparingTo("30.00"); // 6 x 5.00
        verify(bookRepository).incrementAvailableCopies(eq(7L), any());

        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(event.capture());
        assertThat(((BookReturnedEvent) event.getValue()).daysLate()).isEqualTo(6);
    }

    @Test
    void cannotReturnTwice() {
        BookIssue issue = new BookIssue();
        issue.setStatus(IssueStatus.RETURNED);
        issue.setReturnDate(TODAY);
        when(issueRepository.findWithDetailsById(3L)).thenReturn(Optional.of(issue));

        assertThatThrownBy(() -> service.returnBook(new ReturnBookRequest(3L)))
                .isInstanceOf(BusinessRuleException.class);
    }
}
