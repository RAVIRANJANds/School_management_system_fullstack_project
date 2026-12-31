package com.school.management.dto.response;

import java.util.List;

public record SchoolClassResponse(
        Long id, String name, Integer gradeLevel, String academicYear, String description,
        List<SectionResponse> sections, List<SubjectResponse> subjects) {
}
