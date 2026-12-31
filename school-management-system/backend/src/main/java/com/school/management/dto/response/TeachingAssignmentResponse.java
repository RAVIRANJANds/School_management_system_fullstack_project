package com.school.management.dto.response;

public record TeachingAssignmentResponse(
        Long id, Long teacherId, String teacherName,
        Long sectionId, String sectionName, Long classId, String className,
        Long subjectId, String subjectCode, String subjectName) {
}
