package com.school.management.dto.request;

import jakarta.validation.constraints.NotNull;

public record TeachingAssignmentRequest(@NotNull Long teacherId, @NotNull Long sectionId, @NotNull Long subjectId) {
}
