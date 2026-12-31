package com.school.management.dto.request;

import jakarta.validation.constraints.*;

public record BookRequest(
        @NotBlank @Pattern(regexp = "^[0-9Xx-]{10,17}$", message = "ISBN must be 10-17 digits/hyphens") String isbn,
        @NotBlank @Size(max = 255) String title,
        @NotBlank @Size(max = 150) String author,
        @Size(max = 150) String publisher,
        @Min(1000) @Max(2100) Integer publishedYear,
        Long categoryId,
        @NotNull @Min(1) @Max(1000) Integer totalCopies,
        @Size(max = 50) String shelfLocation) {
}
