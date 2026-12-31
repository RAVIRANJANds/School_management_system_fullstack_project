package com.school.management.controller;

import com.school.management.dto.request.AssignSubjectsRequest;
import com.school.management.dto.request.SchoolClassRequest;
import com.school.management.dto.request.SectionRequest;
import com.school.management.dto.response.*;
import com.school.management.service.SchoolClassService;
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

import java.util.List;

@Tag(name = "Classes")
@RestController
@RequestMapping("/api/v1/classes")
@RequiredArgsConstructor
public class SchoolClassController {

    private final SchoolClassService classService;
    private final StudentService studentService;

    @Operation(summary = "All classes with sections and subjects (cached in Redis)")
    @GetMapping
    public ResponseEntity<ApiResponse<List<SchoolClassResponse>>> getAll() {
        return ResponseEntity.ok(ApiResponse.ok(classService.getAll()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SchoolClassResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(classService.getById(id)));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SchoolClassResponse>> create(@Valid @RequestBody SchoolClassRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Class created", classService.create(request)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SchoolClassResponse>> update(@PathVariable Long id,
                                                                   @Valid @RequestBody SchoolClassRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Class updated", classService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        classService.delete(id);
        return ResponseEntity.ok(ApiResponse.message("Class deleted"));
    }

    @Operation(summary = "Replace the list of subjects taught in a class")
    @PutMapping("/{id}/subjects")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SchoolClassResponse>> assignSubjects(@PathVariable Long id,
                                                                           @Valid @RequestBody AssignSubjectsRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Subjects assigned", classService.assignSubjects(id, request)));
    }

    @GetMapping("/{id}/sections")
    public ResponseEntity<ApiResponse<List<SectionResponse>>> sections(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(classService.getSections(id)));
    }

    @PostMapping("/{id}/sections")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SectionResponse>> addSection(@PathVariable Long id,
                                                                   @Valid @RequestBody SectionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Section created", classService.addSection(id, request)));
    }

    @Operation(summary = "Students of every section in this class")
    @GetMapping("/{id}/students")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public ResponseEntity<ApiResponse<PageResponse<StudentResponse>>> students(
            @PathVariable Long id,
            @ParameterObject @PageableDefault(size = 50, sort = "rollNumber") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(studentService.search(null, null, id, null, null, pageable)));
    }
}
