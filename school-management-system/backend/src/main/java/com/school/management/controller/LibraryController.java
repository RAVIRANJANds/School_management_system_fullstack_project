package com.school.management.controller;

import com.school.management.dto.request.IssueBookRequest;
import com.school.management.dto.request.ReturnBookRequest;
import com.school.management.dto.response.ApiResponse;
import com.school.management.dto.response.BookIssueResponse;
import com.school.management.dto.response.PageResponse;
import com.school.management.service.LibraryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Library - issue & return")
@RestController
@RequestMapping("/api/v1/library")
@RequiredArgsConstructor
public class LibraryController {

    private final LibraryService libraryService;

    @Operation(summary = "Issue a book to a student")
    @PostMapping("/issue")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public ResponseEntity<ApiResponse<BookIssueResponse>> issue(@Valid @RequestBody IssueBookRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Book issued", libraryService.issueBook(request)));
    }

    @Operation(summary = "Return a book; calculates the late fine automatically")
    @PostMapping("/return")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public ResponseEntity<ApiResponse<BookIssueResponse>> returnBook(@Valid @RequestBody ReturnBookRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Book returned", libraryService.returnBook(request)));
    }

    @Operation(summary = "Borrowing history of a student")
    @GetMapping("/student/{studentId}/history")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN') or @accessGuard.isOwnStudent(#studentId)")
    public ResponseEntity<ApiResponse<PageResponse<BookIssueResponse>>> history(
            @PathVariable Long studentId,
            @ParameterObject @PageableDefault(size = 20, sort = "issueDate", direction = Sort.Direction.DESC) Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(libraryService.getStudentHistory(studentId, pageable)));
    }

    @Operation(summary = "Currently issued books (optionally only overdue ones)")
    @GetMapping("/issues")
    @PreAuthorize("hasAnyRole('ADMIN','LIBRARIAN')")
    public ResponseEntity<ApiResponse<PageResponse<BookIssueResponse>>> activeIssues(
            @RequestParam(defaultValue = "false") boolean overdueOnly,
            @ParameterObject @PageableDefault(size = 20, sort = "dueDate") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(libraryService.getActiveIssues(overdueOnly, pageable)));
    }
}
