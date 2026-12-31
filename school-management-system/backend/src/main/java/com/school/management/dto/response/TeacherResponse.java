package com.school.management.dto.response;

import com.school.management.enums.EmploymentStatus;
import com.school.management.enums.Gender;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record TeacherResponse(
        Long id, String employeeCode, String firstName, String lastName, String fullName,
        String email, String phone, Gender gender, String qualification, String specialization,
        LocalDate joiningDate, EmploymentStatus status, Long userId, String username,
        LocalDateTime createdAt, LocalDateTime updatedAt) {
}
