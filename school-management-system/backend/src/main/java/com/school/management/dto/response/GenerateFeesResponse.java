package com.school.management.dto.response;

public record GenerateFeesResponse(Long feeStructureId, int created, int skippedAlreadyExisting) {
}
