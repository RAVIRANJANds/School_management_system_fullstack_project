package com.school.management.service.impl;

import com.school.management.dto.request.TeachingAssignmentRequest;
import com.school.management.dto.request.TimetableSlotRequest;
import com.school.management.dto.response.TeachingAssignmentResponse;
import com.school.management.dto.response.TimetableSlotResponse;
import com.school.management.entity.*;
import com.school.management.enums.EmploymentStatus;
import com.school.management.exception.BusinessRuleException;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.mapper.AcademicMapper;
import com.school.management.repository.*;
import com.school.management.service.TeachingAssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TeachingAssignmentServiceImpl implements TeachingAssignmentService {

    private final TeachingAssignmentRepository assignmentRepository;
    private final TimetableSlotRepository slotRepository;
    private final TeacherRepository teacherRepository;
    private final SectionRepository sectionRepository;
    private final SubjectRepository subjectRepository;
    private final SchoolClassRepository classRepository;

    @Override
    @Transactional
    public TeachingAssignmentResponse assign(TeachingAssignmentRequest request) {
        Teacher teacher = teacherRepository.findById(request.teacherId())
                .orElseThrow(() -> new ResourceNotFoundException("Teacher", request.teacherId()));
        if (teacher.getStatus() != EmploymentStatus.ACTIVE) {
            throw new BusinessRuleException("Only ACTIVE teachers can be assigned");
        }
        Section section = sectionRepository.findWithDetailsById(request.sectionId())
                .orElseThrow(() -> new ResourceNotFoundException("Section", request.sectionId()));
        Subject subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new ResourceNotFoundException("Subject", request.subjectId()));

        // Rule: the subject must be part of the class curriculum first
        SchoolClass schoolClass = classRepository.findWithDetailsById(section.getSchoolClass().getId()).orElseThrow();
        boolean taughtInClass = schoolClass.getSubjects().stream().anyMatch(s -> s.getId().equals(subject.getId()));
        if (!taughtInClass) {
            throw new BusinessRuleException("Subject " + subject.getName() + " is not assigned to " + schoolClass.getName()
                    + ". Add it to the class subjects first");
        }
        if (assignmentRepository.existsBySectionIdAndSubjectId(section.getId(), subject.getId())) {
            throw new DuplicateResourceException(subject.getName() + " already has a teacher in this section");
        }

        TeachingAssignment a = new TeachingAssignment();
        a.setTeacher(teacher);
        a.setSection(section);
        a.setSubject(subject);
        return AcademicMapper.toResponse(assignmentRepository.save(a));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeachingAssignmentResponse> getBySection(Long sectionId) {
        return assignmentRepository.findBySectionId(sectionId).stream()
                .map(AcademicMapper::toResponse)
                .sorted(Comparator.comparing(TeachingAssignmentResponse::subjectName))
                .toList();
    }

    @Override
    @Transactional
    public void unassign(Long assignmentId) {
        TeachingAssignment a = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Teaching assignment", assignmentId));
        assignmentRepository.delete(a); // timetable slots are removed by ON DELETE CASCADE
    }

    @Override
    @Transactional
    public TimetableSlotResponse addSlot(TimetableSlotRequest request) {
        TeachingAssignment a = assignmentRepository.findWithDetailsById(request.assignmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Teaching assignment", request.assignmentId()));

        if (slotRepository.teacherHasOverlap(a.getTeacher().getId(), request.dayOfWeek(),
                request.startTime(), request.endTime())) {
            throw new BusinessRuleException(a.getTeacher().getFullName() + " already teaches during this time");
        }
        if (slotRepository.sectionHasOverlap(a.getSection().getId(), request.dayOfWeek(),
                request.startTime(), request.endTime())) {
            throw new BusinessRuleException("This section already has a class during this time");
        }

        TimetableSlot slot = new TimetableSlot();
        slot.setAssignment(a);
        slot.setDayOfWeek(request.dayOfWeek());
        slot.setStartTime(request.startTime());
        slot.setEndTime(request.endTime());
        return AcademicMapper.toResponse(slotRepository.save(slot));
    }

    @Override
    @Transactional(readOnly = true)
    public List<TimetableSlotResponse> getSectionTimetable(Long sectionId) {
        return slotRepository.findBySectionId(sectionId).stream()
                .map(AcademicMapper::toResponse)
                .sorted(Comparator.comparing(TimetableSlotResponse::dayOfWeek)
                        .thenComparing(TimetableSlotResponse::startTime))
                .toList();
    }

    @Override
    @Transactional
    public void deleteSlot(Long slotId) {
        if (!slotRepository.existsById(slotId)) {
            throw new ResourceNotFoundException("Timetable slot", slotId);
        }
        slotRepository.deleteById(slotId);
    }
}
