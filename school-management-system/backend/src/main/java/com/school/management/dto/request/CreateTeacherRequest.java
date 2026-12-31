package com.school.management.dto.request;

import com.school.management.enums.Gender;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record CreateTeacherRequest(
        @NotBlank @Size(max = 30) String employeeCode,
        @NotBlank @Size(max = 50) String firstName,
        @NotBlank @Size(max = 50) String lastName,
        @NotBlank @Email @Size(max = 100) String email,
        @Pattern(regexp = "^[0-9+()\\- ]{7,20}$", message = "Invalid phone number") String phone,
        Gender gender,
        @Size(max = 100) String qualification,
        @Size(max = 100) String specialization,
        @PastOrPresent LocalDate joiningDate,
        @Size(min = 3, max = 50) @Pattern(regexp = "^[a-zA-Z0-9._-]+$") String username,
        @Size(min = 8, max = 100) String password) {
}
