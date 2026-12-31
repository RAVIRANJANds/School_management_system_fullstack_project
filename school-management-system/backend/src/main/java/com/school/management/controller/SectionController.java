package com.school.management.controller;

import com.school.management.dto.request.SectionRequest;
import com.school.management.dto.response.*;
import com.school.management.service.SchoolClassService;
import com.school.management.service.StudentService;
import com.school.management.service.TeachingAssignmentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Sections")
@RestController
@RequestMapping("/api/v1/sections")
@RequiredArgsConstructor
public class SectionController {

    private final SchoolClassService classService;
    private final StudentService studentService;
    private final TeachingAssignmentService assignmentService;

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SectionResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(classService.getSection(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SectionResponse>> update(@PathVariable Long id,
                                                               @Valid @RequestBody SectionRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Section updated", classService.updateSection(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        classService.deleteSection(id);
        return ResponseEntity.ok(ApiResponse.message("Section deleted"));
    }

    @GetMapping("/{id}/students")
    @PreAuthorize("hasRole('ADMIN') or @accessGuard.teachesSection(#id)")
    public ResponseEntity<ApiResponse<PageResponse<StudentResponse>>> students(
            @PathVariable Long id,
            @ParameterObject @PageableDefault(size = 50, sort = "rollNumber") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(studentService.search(null, null, null, id, null, pageable)));
    }

    @GetMapping("/{id}/assignments")
    public ResponseEntity<ApiResponse<List<TeachingAssignmentResponse>>> assignments(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(assignmentService.getBySection(id)));
    }

    @GetMapping("/{id}/timetable")
    public ResponseEntity<ApiResponse<List<TimetableSlotResponse>>> timetable(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(assignmentService.getSectionTimetable(id)));
    }
}
