package com.school.management.dto.response;

import com.school.management.enums.Gender;
import com.school.management.enums.StudentStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** What the API returns - never the JPA entity itself. Cached in Redis as JSON. */
public record StudentResponse(
        Long id, String admissionNumber, Integer rollNumber,
        String firstName, String lastName, String fullName,
        LocalDate dateOfBirth, Gender gender, String email, String phone, String address,
        String guardianName, String guardianPhone, LocalDate admissionDate,
        Long sectionId, String sectionName, Long classId, String className,
        StudentStatus status, Long userId, String username,
        LocalDateTime createdAt, LocalDateTime updatedAt) {
}
