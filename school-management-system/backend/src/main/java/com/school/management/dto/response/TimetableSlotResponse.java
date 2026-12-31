package com.school.management.dto.response;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record TimetableSlotResponse(
        Long id, Long assignmentId, DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime,
        Long teacherId, String teacherName, Long subjectId, String subjectName,
        Long sectionId, String sectionName, String className) {
}
