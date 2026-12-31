package com.school.management.service;

import com.school.management.dto.request.IssueBookRequest;
import com.school.management.dto.request.ReturnBookRequest;
import com.school.management.dto.response.BookIssueResponse;
import com.school.management.dto.response.PageResponse;
import org.springframework.data.domain.Pageable;

public interface LibraryService {

    BookIssueResponse issueBook(IssueBookRequest request);

    BookIssueResponse returnBook(ReturnBookRequest request);

    PageResponse<BookIssueResponse> getStudentHistory(Long studentId, Pageable pageable);

    PageResponse<BookIssueResponse> getActiveIssues(boolean overdueOnly, Pageable pageable);
}
