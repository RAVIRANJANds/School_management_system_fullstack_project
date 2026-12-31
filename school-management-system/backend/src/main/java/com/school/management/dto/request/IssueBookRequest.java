package com.school.management.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** loanDays is optional - the configured default (app.library.loan-days) is used when absent. */
public record IssueBookRequest(@NotNull Long bookId, @NotNull Long studentId, @Min(1) @Max(90) Integer loanDays) {
}
