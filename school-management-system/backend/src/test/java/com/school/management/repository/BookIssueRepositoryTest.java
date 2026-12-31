package com.school.management.repository;

import com.school.management.entity.*;
import com.school.management.enums.Gender;
import com.school.management.enums.IssueStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Repository test against a REAL MySQL database (the MySQL-specific generated
 * column cannot be tested on H2). It runs only when you set TEST_DB_URL,
 * TEST_DB_USERNAME and TEST_DB_PASSWORD for an EMPTY test database - Flyway
 * creates the tables and every test is rolled back afterwards.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@EnabledIfEnvironmentVariable(named = "TEST_DB_URL", matches = ".+")
class BookIssueRepositoryTest {

    @Autowired
    BookRepository bookRepository;
    @Autowired
    BookIssueRepository issueRepository;
    @Autowired
    StudentRepository studentRepository;
    @Autowired
    SchoolClassRepository classRepository;
    @Autowired
    SectionRepository sectionRepository;

    private Student student() {
        SchoolClass c = new SchoolClass();
        c.setName("Grade 9");
        c.setGradeLevel(9);
        c.setAcademicYear("2026-2027");
        classRepository.save(c);
        Section s = new Section();
        s.setName("Z");
        s.setCapacity(30);
        s.setSchoolClass(c);
        sectionRepository.save(s);
        Student st = new Student();
        st.setAdmissionNumber("IT-" + System.nanoTime());
        st.setRollNumber(1);
        st.setFirstName("Test");
        st.setLastName("Student");
        st.setDateOfBirth(LocalDate.of(2012, 1, 1));
        st.setGender(Gender.MALE);
        st.setGuardianName("Guardian");
        st.setGuardianPhone("9999999999");
        st.setAdmissionDate(LocalDate.now());
        st.setSection(s);
        return studentRepository.save(st);
    }

    private Book book(int copies) {
        Book b = new Book();
        b.setIsbn("IT" + (System.nanoTime() % 1_000_000_000L));
        b.setTitle("Clean Code");
        b.setAuthor("Robert Martin");
        b.setTotalCopies(copies);
        b.setAvailableCopies(copies);
        return bookRepository.save(b);
    }

    private BookIssue issue(Book book, Student student) {
        BookIssue i = new BookIssue();
        i.setBook(book);
        i.setStudent(student);
        i.setIssueDate(LocalDate.now());
        i.setDueDate(LocalDate.now().plusDays(14));
        i.setStatus(IssueStatus.ISSUED);
        i.setFineAmount(BigDecimal.ZERO);
        i.setIssuedBy("test");
        return i;
    }

    @Test
    void atomicDecrementStopsAtZero() {
        Book b = book(1);
        assertThat(bookRepository.decrementAvailableCopies(b.getId(), LocalDateTime.now())).isEqualTo(1);
        assertThat(bookRepository.decrementAvailableCopies(b.getId(), LocalDateTime.now())).isZero();
    }

    @Test
    void databaseBlocksSecondActiveIssueOfSameBook() {
        Student s = student();
        Book b = book(5);
        issueRepository.saveAndFlush(issue(b, s));

        assertThatThrownBy(() -> issueRepository.saveAndFlush(issue(b, s)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void returnedIssueAllowsBorrowingAgain() {
        Student s = student();
        Book b = book(5);
        BookIssue first = issue(b, s);
        first.setStatus(IssueStatus.RETURNED);
        first.setReturnDate(LocalDate.now());
        issueRepository.saveAndFlush(first);

        issueRepository.saveAndFlush(issue(b, s)); // no exception: the old one is RETURNED
        assertThat(issueRepository.countByStudentIdAndStatus(s.getId(), IssueStatus.ISSUED)).isEqualTo(1);
    }
}
