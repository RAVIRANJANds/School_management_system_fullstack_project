package com.school.management.service.impl;

import com.school.management.dto.request.MarkStudentAttendanceRequest;
import com.school.management.dto.request.MarkTeacherAttendanceRequest;
import com.school.management.dto.response.AttendanceRecordResponse;
import com.school.management.dto.response.DailyAttendanceResponse;
import com.school.management.dto.response.MonthlyAttendanceReportResponse;
import com.school.management.dto.response.PageResponse;
import com.school.management.entity.*;
import com.school.management.enums.AttendanceStatus;
import com.school.management.enums.EmploymentStatus;
import com.school.management.enums.StudentStatus;
import com.school.management.exception.BadRequestException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.repository.*;
import com.school.management.security.SecurityUtils;
import com.school.management.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Attendance is written many times a day and must always be current, so it is
 * NOT cached. Marking is an "upsert": the first call creates rows, later calls
 * for the same date correct them (unique key: student + date).
 */
@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private final StudentAttendanceRepository studentAttendanceRepository;
    private final TeacherAttendanceRepository teacherAttendanceRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final SectionRepository sectionRepository;
    private final Clock clock;

    // ================================================================ students

    @Override
    @Transactional
    public DailyAttendanceResponse markStudentAttendance(MarkStudentAttendanceRequest request) {
        Section section = findSection(request.sectionId());
        List<Long> ids = request.entries().stream().map(MarkStudentAttendanceRequest.Entry::studentId).toList();
        ensureNoDuplicates(ids);

        Map<Long, Student> students = studentRepository.findByIdIn(ids).stream()
                .collect(Collectors.toMap(Student::getId, Function.identity()));
        for (Long id : ids) {
            Student s = students.get(id);
            if (s == null) {
                throw new ResourceNotFoundException("Student", id);
            }
            if (!s.getSection().getId().equals(section.getId())) {
                throw new BadRequestException("Student " + id + " does not belong to this section");
            }
        }

        // One query for all existing rows of that date, instead of one query per student
        Map<Long, StudentAttendance> existing = studentAttendanceRepository
                .findByStudentIdInAndAttendanceDate(ids, request.date()).stream()
                .collect(Collectors.toMap(a -> a.getStudent().getId(), Function.identity()));

        String markedBy = SecurityUtils.currentUsername();
        List<StudentAttendance> toSave = new ArrayList<>();
        for (MarkStudentAttendanceRequest.Entry e : request.entries()) {
            StudentAttendance a = existing.getOrDefault(e.studentId(), new StudentAttendance());
            a.setStudent(students.get(e.studentId()));
            a.setSection(section);
            a.setAttendanceDate(request.date());
            a.setStatus(e.status());
            a.setRemarks(e.remarks());
            a.setMarkedBy(markedBy);
            toSave.add(a);
        }
        studentAttendanceRepository.saveAll(toSave);
        studentAttendanceRepository.flush();
        return getDailyStudentAttendance(section.getId(), request.date());
    }

    @Override
    @Transactional(readOnly = true)
    public DailyAttendanceResponse getDailyStudentAttendance(Long sectionId, LocalDate date) {
        Section section = findSection(sectionId);
        LocalDate day = date != null ? date : LocalDate.now(clock);
        List<Student> students = studentRepository.findBySectionIdAndStatusOrderByRollNumberAsc(sectionId, StudentStatus.ACTIVE);
        Map<Long, StudentAttendance> marked = studentAttendanceRepository.findBySectionIdAndAttendanceDate(sectionId, day)
                .stream().collect(Collectors.toMap(a -> a.getStudent().getId(), Function.identity()));

        String sectionName = section.getSchoolClass().getName() + " - " + section.getName();
        List<AttendanceRecordResponse> rows = students.stream().map(s -> {
            StudentAttendance a = marked.get(s.getId());
            return new AttendanceRecordResponse(a != null ? a.getId() : null, s.getId(), s.getFullName(), s.getRollNumber(),
                    day, a != null ? a.getStatus() : null, a != null ? a.getRemarks() : null,
                    a != null ? a.getMarkedBy() : null, sectionId, sectionName);
        }).toList();
        return summarize(day, sectionId, sectionName, rows);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AttendanceRecordResponse> getStudentHistory(Long studentId, LocalDate from, LocalDate to,
                                                                   Pageable pageable) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", studentId));
        LocalDate[] range = range(from, to);
        return PageResponse.from(studentAttendanceRepository
                .findByStudentIdAndAttendanceDateBetween(studentId, range[0], range[1], pageable)
                .map(a -> new AttendanceRecordResponse(a.getId(), studentId, student.getFullName(), student.getRollNumber(),
                        a.getAttendanceDate(), a.getStatus(), a.getRemarks(), a.getMarkedBy(),
                        a.getSection().getId(), a.getSection().getName())));
    }

    @Override
    @Transactional(readOnly = true)
    public MonthlyAttendanceReportResponse getMonthlyStudentReport(Long sectionId, YearMonth month) {
        Section section = findSection(sectionId);
        List<AttendanceCountView> rows = studentAttendanceRepository.monthlyReport(
                sectionId, month.atDay(1), month.atEndOfMonth());
        return new MonthlyAttendanceReportResponse(month.getYear(), month.getMonthValue(), sectionId,
                section.getSchoolClass().getName() + " - " + section.getName(), toRows(rows));
    }

    // ================================================================ teachers

    @Override
    @Transactional
    public DailyAttendanceResponse markTeacherAttendance(MarkTeacherAttendanceRequest request) {
        List<Long> ids = request.entries().stream().map(MarkTeacherAttendanceRequest.Entry::teacherId).toList();
        ensureNoDuplicates(ids);
        Map<Long, Teacher> teachers = teacherRepository.findByIdIn(ids).stream()
                .collect(Collectors.toMap(Teacher::getId, Function.identity()));
        ids.stream().filter(id -> !teachers.containsKey(id)).findFirst().ifPresent(id -> {
            throw new ResourceNotFoundException("Teacher", id);
        });

        Map<Long, TeacherAttendance> existing = teacherAttendanceRepository
                .findByTeacherIdInAndAttendanceDate(ids, request.date()).stream()
                .collect(Collectors.toMap(a -> a.getTeacher().getId(), Function.identity()));

        String markedBy = SecurityUtils.currentUsername();
        List<TeacherAttendance> toSave = new ArrayList<>();
        for (MarkTeacherAttendanceRequest.Entry e : request.entries()) {
            TeacherAttendance a = existing.getOrDefault(e.teacherId(), new TeacherAttendance());
            a.setTeacher(teachers.get(e.teacherId()));
            a.setAttendanceDate(request.date());
            a.setStatus(e.status());
            a.setRemarks(e.remarks());
            a.setMarkedBy(markedBy);
            toSave.add(a);
        }
        teacherAttendanceRepository.saveAll(toSave);
        teacherAttendanceRepository.flush();
        return getDailyTeacherAttendance(request.date());
    }

    @Override
    @Transactional(readOnly = true)
    public DailyAttendanceResponse getDailyTeacherAttendance(LocalDate date) {
        LocalDate day = date != null ? date : LocalDate.now(clock);
        List<Teacher> teachers = teacherRepository.findByStatusOrderByFirstNameAsc(EmploymentStatus.ACTIVE);
        Map<Long, TeacherAttendance> marked = teacherAttendanceRepository.findByAttendanceDate(day).stream()
                .collect(Collectors.toMap(a -> a.getTeacher().getId(), Function.identity()));
        List<AttendanceRecordResponse> rows = teachers.stream().map(t -> {
            TeacherAttendance a = marked.get(t.getId());
            return new AttendanceRecordResponse(a != null ? a.getId() : null, t.getId(), t.getFullName(), null, day,
                    a != null ? a.getStatus() : null, a != null ? a.getRemarks() : null,
                    a != null ? a.getMarkedBy() : null, null, null);
        }).toList();
        return summarize(day, null, null, rows);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AttendanceRecordResponse> getTeacherHistory(Long teacherId, LocalDate from, LocalDate to,
                                                                   Pageable pageable) {
        Teacher teacher = teacherRepository.findById(teacherId)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher", teacherId));
        LocalDate[] range = range(from, to);
        return PageResponse.from(teacherAttendanceRepository
                .findByTeacherIdAndAttendanceDateBetween(teacherId, range[0], range[1], pageable)
                .map(a -> new AttendanceRecordResponse(a.getId(), teacherId, teacher.getFullName(), null,
                        a.getAttendanceDate(), a.getStatus(), a.getRemarks(), a.getMarkedBy(), null, null)));
    }

    @Override
    @Transactional(readOnly = true)
    public MonthlyAttendanceReportResponse getMonthlyTeacherReport(YearMonth month) {
        List<AttendanceCountView> rows = teacherAttendanceRepository.monthlyReport(month.atDay(1), month.atEndOfMonth());
        return new MonthlyAttendanceReportResponse(month.getYear(), month.getMonthValue(), null, "Teachers", toRows(rows));
    }

    // ================================================================ helpers

    private DailyAttendanceResponse summarize(LocalDate day, Long sectionId, String sectionName,
                                              List<AttendanceRecordResponse> rows) {
        Map<AttendanceStatus, Long> counts = rows.stream().filter(r -> r.status() != null)
                .collect(Collectors.groupingBy(AttendanceRecordResponse::status, Collectors.counting()));
        long unmarked = rows.stream().filter(r -> r.status() == null).count();
        return new DailyAttendanceResponse(day, sectionId, sectionName, rows.size(),
                counts.getOrDefault(AttendanceStatus.PRESENT, 0L), counts.getOrDefault(AttendanceStatus.ABSENT, 0L),
                counts.getOrDefault(AttendanceStatus.LATE, 0L), counts.getOrDefault(AttendanceStatus.LEAVE, 0L),
                unmarked, rows);
    }

    /** Attendance % counts LATE as attended. */
    private List<MonthlyAttendanceReportResponse.Row> toRows(List<AttendanceCountView> views) {
        return views.stream().map(v -> {
            long total = v.getTotalCount();
            double pct = total == 0 ? 0 : Math.round((v.getPresentCount() + v.getLateCount()) * 10000.0 / total) / 100.0;
            return new MonthlyAttendanceReportResponse.Row(v.getPersonId(), v.getRollNumber(), v.getName(),
                    v.getPresentCount(), v.getAbsentCount(), v.getLateCount(), v.getLeaveCount(), total, pct);
        }).toList();
    }

    private LocalDate[] range(LocalDate from, LocalDate to) {
        LocalDate end = to != null ? to : LocalDate.now(clock);
        LocalDate start = from != null ? from : end.minusDays(30);
        if (start.isAfter(end)) {
            throw new BadRequestException("'from' must be on or before 'to'");
        }
        return new LocalDate[]{start, end};
    }

    private void ensureNoDuplicates(List<Long> ids) {
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new BadRequestException("The same person appears more than once in the request");
        }
    }

    private Section findSection(Long id) {
        return sectionRepository.findWithDetailsById(id).orElseThrow(() -> new ResourceNotFoundException("Section", id));
    }
}
