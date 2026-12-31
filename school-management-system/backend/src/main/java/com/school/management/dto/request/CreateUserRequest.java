package com.school.management.dto.request;

import com.school.management.enums.RoleName;
import jakarta.validation.constraints.*;

import java.util.Set;

public record CreateUserRequest(
        @NotBlank @Size(min = 3, max = 50)
        @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Only letters, digits, dot, underscore and hyphen are allowed")
        String username,
        @NotBlank @Email @Size(max = 100) String email,
        @NotBlank @Size(min = 8, max = 100, message = "Password must be 8-100 characters") String password,
        @NotEmpty(message = "At least one role is required") Set<RoleName> roles) {
}
