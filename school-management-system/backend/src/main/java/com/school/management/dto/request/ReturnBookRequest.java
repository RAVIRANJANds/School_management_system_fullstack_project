package com.school.management.dto.request;

import jakarta.validation.constraints.NotNull;

public record ReturnBookRequest(@NotNull Long issueId) {
}
