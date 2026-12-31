package com.school.management.controller;

import com.school.management.dto.request.CreateStudentRequest;
import com.school.management.dto.request.UpdateStudentRequest;
import com.school.management.dto.response.ApiResponse;
import com.school.management.dto.response.PageResponse;
import com.school.management.dto.response.StudentResponse;
import com.school.management.enums.StudentStatus;
import com.school.management.service.StudentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Students")
@RestController
@RequestMapping("/api/v1/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;

    /** @Valid triggers Bean Validation on the request body; @RequestBody reads JSON into the record. */
    @Operation(summary = "Register a new student (optionally with a STUDENT login)")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<StudentResponse>> create(@Valid @RequestBody CreateStudentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Student registered", studentService.create(request)));
    }

    @Operation(summary = "Search students by name, roll number, class, section or status (paginated)")
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','LIBRARIAN','TRANSPORT_MANAGER')")
    public ResponseEntity<ApiResponse<PageResponse<StudentResponse>>> search(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Integer rollNumber,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) Long sectionId,
            @RequestParam(required = false) StudentStatus status,
            @ParameterObject @PageableDefault(size = 20, sort = "firstName") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(
                studentService.search(name, rollNumber, classId, sectionId, status, pageable)));
    }

    @Operation(summary = "Logged-in student's own profile")
    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<StudentResponse>> me() {
        return ResponseEntity.ok(ApiResponse.ok(studentService.getMyProfile()));
    }

    /** @PathVariable binds {id} from the URL. Students may only read their own record. */
    @Operation(summary = "Get a student by id (cached in Redis)")
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER','LIBRARIAN','TRANSPORT_MANAGER') or @accessGuard.isOwnStudent(#id)")
    public ResponseEntity<ApiResponse<StudentResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(studentService.getById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<StudentResponse>> update(@PathVariable Long id,
                                                               @Valid @RequestBody UpdateStudentRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Student updated", studentService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        studentService.delete(id);
        return ResponseEntity.ok(ApiResponse.message("Student deleted"));
    }
}
