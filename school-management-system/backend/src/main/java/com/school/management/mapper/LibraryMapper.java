package com.school.management.mapper;

import com.school.management.dto.response.BookCategoryResponse;
import com.school.management.dto.response.BookIssueResponse;
import com.school.management.dto.response.BookResponse;
import com.school.management.entity.Book;
import com.school.management.entity.BookCategory;
import com.school.management.entity.BookIssue;
import com.school.management.enums.IssueStatus;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class LibraryMapper {

    private LibraryMapper() {
    }

    public static BookCategoryResponse toResponse(BookCategory c) {
        return new BookCategoryResponse(c.getId(), c.getName(), c.getDescription());
    }

    public static BookResponse toResponse(Book b) {
        BookCategory c = b.getCategory();
        return new BookResponse(b.getId(), b.getIsbn(), b.getTitle(), b.getAuthor(), b.getPublisher(),
                b.getPublishedYear(), c != null ? c.getId() : null, c != null ? c.getName() : null,
                b.getTotalCopies(), b.getAvailableCopies(), b.getShelfLocation(),
                b.getCreatedAt(), b.getUpdatedAt());
    }

    public static BookIssueResponse toResponse(BookIssue i, LocalDate today) {
        LocalDate compareDate = i.getStatus() == IssueStatus.RETURNED ? i.getReturnDate() : today;
        long daysOverdue = Math.max(0, ChronoUnit.DAYS.between(i.getDueDate(), compareDate));
        return new BookIssueResponse(i.getId(),
                i.getBook().getId(), i.getBook().getTitle(), i.getBook().getIsbn(),
                i.getStudent().getId(), i.getStudent().getFullName(), i.getStudent().getAdmissionNumber(),
                i.getIssueDate(), i.getDueDate(), i.getReturnDate(), i.getStatus(), i.getFineAmount(),
                daysOverdue > 0, daysOverdue, i.getIssuedBy(), i.getReturnedTo());
    }
}
