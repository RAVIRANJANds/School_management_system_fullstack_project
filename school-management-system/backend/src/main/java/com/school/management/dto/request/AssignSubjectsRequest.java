package com.school.management.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.Set;

/** Replaces the full list of subjects of a class (an empty set removes all). */
public record AssignSubjectsRequest(@NotNull Set<Long> subjectIds) {
}
