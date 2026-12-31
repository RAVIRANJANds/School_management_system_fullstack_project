package com.school.management.dto.response;

import java.time.LocalDateTime;

public record BookResponse(
        Long id, String isbn, String title, String author, String publisher, Integer publishedYear,
        Long categoryId, String categoryName, Integer totalCopies, Integer availableCopies,
        String shelfLocation, LocalDateTime createdAt, LocalDateTime updatedAt) {
}
