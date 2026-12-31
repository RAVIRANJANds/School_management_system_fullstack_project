package com.school.management.mapper;

import com.school.management.dto.response.*;
import com.school.management.entity.*;

import java.util.Comparator;
import java.util.List;

public final class AcademicMapper {

    private AcademicMapper() {
    }

    public static SubjectResponse toResponse(Subject s) {
        return new SubjectResponse(s.getId(), s.getCode(), s.getName(), s.getDescription());
    }

    public static SectionResponse toResponse(Section s) {
        Teacher teacher = s.getClassTeacher();
        return new SectionResponse(s.getId(), s.getName(), s.getCapacity(), s.getRoomNumber(),
                s.getSchoolClass().getId(), s.getSchoolClass().getName(),
                teacher != null ? teacher.getId() : null,
                teacher != null ? teacher.getFullName() : null);
    }

    /** Expects sections and subjects to be already fetched (see SchoolClassRepository). */
    public static SchoolClassResponse toResponse(SchoolClass c) {
        List<SectionResponse> sections = c.getSections().stream()
                .map(AcademicMapper::toResponse)
                .sorted(Comparator.comparing(SectionResponse::name))
                .toList();
        List<SubjectResponse> subjects = c.getSubjects().stream()
                .map(AcademicMapper::toResponse)
                .sorted(Comparator.comparing(SubjectResponse::name))
                .toList();
        return new SchoolClassResponse(c.getId(), c.getName(), c.getGradeLevel(), c.getAcademicYear(),
                c.getDescription(), sections, subjects);
    }

    public static TeachingAssignmentResponse toResponse(TeachingAssignment a) {
        Section section = a.getSection();
        return new TeachingAssignmentResponse(a.getId(),
                a.getTeacher().getId(), a.getTeacher().getFullName(),
                section.getId(), section.getName(),
                section.getSchoolClass().getId(), section.getSchoolClass().getName(),
                a.getSubject().getId(), a.getSubject().getCode(), a.getSubject().getName());
    }

    public static TimetableSlotResponse toResponse(TimetableSlot t) {
        TeachingAssignment a = t.getAssignment();
        return new TimetableSlotResponse(t.getId(), a.getId(), t.getDayOfWeek(), t.getStartTime(), t.getEndTime(),
                a.getTeacher().getId(), a.getTeacher().getFullName(),
                a.getSubject().getId(), a.getSubject().getName(),
                a.getSection().getId(), a.getSection().getName(), a.getSection().getSchoolClass().getName());
    }
}
