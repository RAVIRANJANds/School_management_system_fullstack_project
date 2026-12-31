package com.school.management.service.impl;

import com.school.management.dto.request.CreateTeacherRequest;
import com.school.management.dto.request.UpdateTeacherRequest;
import com.school.management.dto.response.PageResponse;
import com.school.management.dto.response.TeacherResponse;
import com.school.management.dto.response.TeachingAssignmentResponse;
import com.school.management.dto.response.TimetableSlotResponse;
import com.school.management.entity.Teacher;
import com.school.management.entity.User;
import com.school.management.enums.EmploymentStatus;
import com.school.management.enums.RoleName;
import com.school.management.exception.BadRequestException;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.mapper.AcademicMapper;
import com.school.management.mapper.TeacherMapper;
import com.school.management.redis.CacheNames;
import com.school.management.repository.TeacherRepository;
import com.school.management.repository.TeachingAssignmentRepository;
import com.school.management.repository.TimetableSlotRepository;
import com.school.management.repository.UserRepository;
import com.school.management.security.SecurityUtils;
import com.school.management.service.TeacherService;
import com.school.management.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TeacherServiceImpl implements TeacherService {

    private final TeacherRepository teacherRepository;
    private final TeachingAssignmentRepository assignmentRepository;
    private final TimetableSlotRepository timetableSlotRepository;
    private final UserRepository userRepository;
    private final UserService userService;

    @Override
    @Transactional
    public TeacherResponse create(CreateTeacherRequest request) {
        if (teacherRepository.existsByEmployeeCode(request.employeeCode().trim())) {
            throw new DuplicateResourceException("Employee code '" + request.employeeCode() + "' already exists");
        }
        if (teacherRepository.existsByEmail(request.email().trim())) {
            throw new DuplicateResourceException("A teacher with email '" + request.email() + "' already exists");
        }
        Teacher teacher = TeacherMapper.toEntity(request);
        if (request.username() != null && !request.username().isBlank()) {
            if (request.password() == null || request.password().isBlank()) {
                throw new BadRequestException("A password is required when a username is provided");
            }
            teacher.setUser(userService.createAccount(request.username().trim(), request.email().trim(),
                    request.password(), RoleName.TEACHER));
        }
        Teacher saved = teacherRepository.save(teacher);
        log.info("Created teacher id={} code={}", saved.getId(), saved.getEmployeeCode());
        return TeacherMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public TeacherResponse getById(Long id) {
        return TeacherMapper.toResponse(teacherRepository.findWithUserById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher", id)));
    }

    @Override
    @Transactional(readOnly = true)
    public TeacherResponse getMyProfile() {
        Long userId = SecurityUtils.currentUser()
                .orElseThrow(() -> new ResourceNotFoundException("No logged-in user")).getId();
        Teacher teacher = teacherRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No teacher profile linked to this account"));
        return getById(teacher.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<TeacherResponse> search(String name, EmploymentStatus status, Pageable pageable) {
        String filter = name != null && !name.isBlank() ? name.trim() : null;
        return PageResponse.from(teacherRepository.search(filter, status, pageable).map(TeacherMapper::toResponse));
    }

    /** Class responses show the class-teacher name, so the classes cache is cleared too. */
    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.CLASSES, allEntries = true)
    public TeacherResponse update(Long id, UpdateTeacherRequest request) {
        Teacher teacher = teacherRepository.findWithUserById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher", id));
        if (teacherRepository.existsByEmailAndIdNot(request.email().trim(), id)) {
            throw new DuplicateResourceException("A teacher with email '" + request.email() + "' already exists");
        }
        TeacherMapper.updateEntity(teacher, request);
        teacherRepository.flush();
        return TeacherMapper.toResponse(teacher);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.CLASSES, allEntries = true)
    public void delete(Long id) {
        Teacher teacher = teacherRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher", id));
        User user = teacher.getUser();
        teacherRepository.delete(teacher);
        teacherRepository.flush(); // surfaces FK errors (teacher still has assignments) as 409
        if (user != null) {
            userRepository.delete(user);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<TeachingAssignmentResponse> getAssignments(Long teacherId) {
        ensureExists(teacherId);
        return assignmentRepository.findByTeacherId(teacherId).stream()
                .map(AcademicMapper::toResponse)
                .sorted(Comparator.comparing(TeachingAssignmentResponse::className)
                        .thenComparing(TeachingAssignmentResponse::sectionName))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<TimetableSlotResponse> getSchedule(Long teacherId) {
        ensureExists(teacherId);
        return timetableSlotRepository.findByTeacherId(teacherId).stream()
                .map(AcademicMapper::toResponse)
                .sorted(Comparator.comparing(TimetableSlotResponse::dayOfWeek)   // enum order: MONDAY..SUNDAY
                        .thenComparing(TimetableSlotResponse::startTime))
                .toList();
    }

    private void ensureExists(Long teacherId) {
        if (!teacherRepository.existsById(teacherId)) {
            throw new ResourceNotFoundException("Teacher", teacherId);
        }
    }
}
