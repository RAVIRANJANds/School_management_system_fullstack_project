package com.school.management.dto.request;

import com.school.management.enums.Gender;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

/**
 * Bean Validation annotations are checked automatically when the controller
 * parameter is marked @Valid. Failures become a 400 response with field errors.
 * username/password are optional: fill them to also create a STUDENT login.
 */
public record CreateStudentRequest(
        @NotBlank @Size(max = 30) String admissionNumber,
        @NotNull @Positive Integer rollNumber,
        @NotBlank @Size(max = 50) String firstName,
        @NotBlank @Size(max = 50) String lastName,
        @NotNull @Past(message = "Date of birth must be in the past") LocalDate dateOfBirth,
        @NotNull Gender gender,
        @Email @Size(max = 100) String email,
        @Pattern(regexp = "^[0-9+()\\- ]{7,20}$", message = "Invalid phone number") String phone,
        @Size(max = 255) String address,
        @NotBlank @Size(max = 100) String guardianName,
        @NotBlank @Pattern(regexp = "^[0-9+()\\- ]{7,20}$", message = "Invalid phone number") String guardianPhone,
        @PastOrPresent LocalDate admissionDate,
        @NotNull Long sectionId,
        @Size(min = 3, max = 50) @Pattern(regexp = "^[a-zA-Z0-9._-]+$") String username,
        @Size(min = 8, max = 100) String password) {
}
