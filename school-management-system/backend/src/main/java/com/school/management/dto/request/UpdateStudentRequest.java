package com.school.management.dto.request;

import com.school.management.enums.Gender;
import com.school.management.enums.StudentStatus;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record UpdateStudentRequest(
        @NotNull @Positive Integer rollNumber,
        @NotBlank @Size(max = 50) String firstName,
        @NotBlank @Size(max = 50) String lastName,
        @NotNull @Past LocalDate dateOfBirth,
        @NotNull Gender gender,
        @Email @Size(max = 100) String email,
        @Pattern(regexp = "^[0-9+()\\- ]{7,20}$", message = "Invalid phone number") String phone,
        @Size(max = 255) String address,
        @NotBlank @Size(max = 100) String guardianName,
        @NotBlank @Pattern(regexp = "^[0-9+()\\- ]{7,20}$", message = "Invalid phone number") String guardianPhone,
        @NotNull Long sectionId,
        @NotNull StudentStatus status) {
}
