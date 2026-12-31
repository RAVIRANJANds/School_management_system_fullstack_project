package com.school.management.dto.response;

public record SectionResponse(
        Long id, String name, Integer capacity, String roomNumber,
        Long classId, String className, Long classTeacherId, String classTeacherName) {
}
