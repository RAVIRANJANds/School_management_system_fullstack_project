package com.school.management.controller;

import com.school.management.dto.request.TeachingAssignmentRequest;
import com.school.management.dto.request.TimetableSlotRequest;
import com.school.management.dto.response.ApiResponse;
import com.school.management.dto.response.TeachingAssignmentResponse;
import com.school.management.dto.response.TimetableSlotResponse;
import com.school.management.service.TeachingAssignmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Teaching assignments & timetable")
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class TeachingAssignmentController {

    private final TeachingAssignmentService assignmentService;

    @Operation(summary = "Assign a teacher to teach a subject in a section")
    @PostMapping("/teaching-assignments")
    public ResponseEntity<ApiResponse<TeachingAssignmentResponse>> assign(@Valid @RequestBody TeachingAssignmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Teacher assigned", assignmentService.assign(request)));
    }

    @DeleteMapping("/teaching-assignments/{id}")
    public ResponseEntity<ApiResponse<Void>> unassign(@PathVariable Long id) {
        assignmentService.unassign(id);
        return ResponseEntity.ok(ApiResponse.message("Assignment removed"));
    }

    @Operation(summary = "Add a weekly timetable slot for an assignment (checks overlaps)")
    @PostMapping("/timetable-slots")
    public ResponseEntity<ApiResponse<TimetableSlotResponse>> addSlot(@Valid @RequestBody TimetableSlotRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Slot added", assignmentService.addSlot(request)));
    }

    @DeleteMapping("/timetable-slots/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteSlot(@PathVariable Long id) {
        assignmentService.deleteSlot(id);
        return ResponseEntity.ok(ApiResponse.message("Slot removed"));
    }
}
