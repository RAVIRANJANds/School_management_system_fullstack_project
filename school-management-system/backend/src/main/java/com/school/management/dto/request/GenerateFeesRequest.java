package com.school.management.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** Creates one fee record per ACTIVE student of the structure's class. */
public record GenerateFeesRequest(@NotNull Long feeStructureId, @NotNull LocalDate dueDate) {
}
