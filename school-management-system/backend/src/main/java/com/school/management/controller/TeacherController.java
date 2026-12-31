package com.school.management.controller;

import com.school.management.dto.request.CreateTeacherRequest;
import com.school.management.dto.request.UpdateTeacherRequest;
import com.school.management.dto.response.*;
import com.school.management.enums.EmploymentStatus;
import com.school.management.service.TeacherService;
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

@Tag(name = "Teachers")
@RestController
@RequestMapping("/api/v1/teachers")
@RequiredArgsConstructor
public class TeacherController {

    private final TeacherService teacherService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<TeacherResponse>> create(@Valid @RequestBody CreateTeacherRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Teacher created", teacherService.create(request)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public ResponseEntity<ApiResponse<PageResponse<TeacherResponse>>> search(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) EmploymentStatus status,
            @ParameterObject @PageableDefault(size = 20, sort = "firstName") Pageable pageable) {
        return ResponseEntity.ok(ApiResponse.ok(teacherService.search(name, status, pageable)));
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<TeacherResponse>> me() {
        return ResponseEntity.ok(ApiResponse.ok(teacherService.getMyProfile()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public ResponseEntity<ApiResponse<TeacherResponse>> getById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(teacherService.getById(id)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<TeacherResponse>> update(@PathVariable Long id,
                                                               @Valid @RequestBody UpdateTeacherRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("Teacher updated", teacherService.update(id, request)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> delete(@PathVariable Long id) {
        teacherService.delete(id);
        return ResponseEntity.ok(ApiResponse.message("Teacher deleted"));
    }

    @GetMapping("/{id}/assignments")
    @PreAuthorize("hasRole('ADMIN') or @accessGuard.isSelfTeacher(#id)")
    public ResponseEntity<ApiResponse<List<TeachingAssignmentResponse>>> assignments(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(teacherService.getAssignments(id)));
    }

    @GetMapping("/{id}/schedule")
    @PreAuthorize("hasRole('ADMIN') or @accessGuard.isSelfTeacher(#id)")
    public ResponseEntity<ApiResponse<List<TimetableSlotResponse>>> schedule(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(teacherService.getSchedule(id)));
    }
}
