package com.school.management.service.impl;

import com.school.management.dto.request.CreateStudentRequest;
import com.school.management.dto.request.UpdateStudentRequest;
import com.school.management.dto.response.PageResponse;
import com.school.management.dto.response.StudentResponse;
import com.school.management.entity.Section;
import com.school.management.entity.Student;
import com.school.management.entity.User;
import com.school.management.enums.RoleName;
import com.school.management.enums.StudentStatus;
import com.school.management.exception.BadRequestException;
import com.school.management.exception.BusinessRuleException;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.kafka.event.StudentRegisteredEvent;
import com.school.management.mapper.StudentMapper;
import com.school.management.redis.CacheNames;
import com.school.management.repository.SectionRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.repository.UserRepository;
import com.school.management.security.SecurityUtils;
import com.school.management.security.UserPrincipal;
import com.school.management.service.StudentService;
import com.school.management.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class StudentServiceImpl implements StudentService {

    private final StudentRepository studentRepository;
    private final SectionRepository sectionRepository;
    private final UserRepository userRepository;
    private final UserService userService;
    private final ApplicationEventPublisher eventPublisher;

    /**
     * @Transactional: everything in this method runs in ONE database transaction.
     * If any exception is thrown (e.g. the login account cannot be created),
     * ALL changes are rolled back - we never end up with half a student.
     */
    @Override
    @Transactional
    public StudentResponse create(CreateStudentRequest request) {
        if (studentRepository.existsByAdmissionNumber(request.admissionNumber().trim())) {
            throw new DuplicateResourceException("Admission number '" + request.admissionNumber() + "' already exists");
        }
        if (hasText(request.email()) && studentRepository.existsByEmail(request.email().trim())) {
            throw new DuplicateResourceException("A student with email '" + request.email() + "' already exists");
        }
        Section section = findSection(request.sectionId());
        if (studentRepository.existsBySectionIdAndRollNumber(section.getId(), request.rollNumber())) {
            throw new DuplicateResourceException("Roll number " + request.rollNumber() + " is already used in this section");
        }
        ensureSectionHasSpace(section);

        Student student = StudentMapper.toEntity(request, section);
        student.setUser(createLoginIfRequested(request));
        Student saved = studentRepository.save(student);
        log.info("Registered student id={} admissionNumber={}", saved.getId(), saved.getAdmissionNumber());

        // In-memory event; AfterCommitEventRelay forwards it to Kafka once the transaction commits.
        eventPublisher.publishEvent(StudentRegisteredEvent.of(saved.getId(), saved.getAdmissionNumber(),
                saved.getFullName(), saved.getEmail(), section.getId(),
                section.getSchoolClass().getName(), section.getName()));

        return StudentMapper.toResponse(saved);
    }

    /**
     * @Cacheable: first call -> cache MISS -> method runs, result stored in Redis
     * under "school:students::{id}". Next calls -> cache HIT -> method is skipped
     * entirely, no SQL is executed.
     */
    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheNames.STUDENTS, key = "#id")
    public StudentResponse getById(Long id) {
        log.debug("Cache miss - loading student {} from MySQL", id);
        return StudentMapper.toResponse(findWithDetails(id));
    }

    @Override
    @Transactional(readOnly = true)
    public StudentResponse getMyProfile() {
        UserPrincipal user = SecurityUtils.currentUser()
                .orElseThrow(() -> new ResourceNotFoundException("No logged-in user"));
        Student student = studentRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("No student profile linked to this account"));
        return StudentMapper.toResponse(findWithDetails(student.getId()));
    }

    /** Search results are NOT cached: too many filter combinations and they change often. */
    @Override
    @Transactional(readOnly = true)
    public PageResponse<StudentResponse> search(String name, Integer rollNumber, Long classId, Long sectionId,
                                                StudentStatus status, Pageable pageable) {
        String nameFilter = hasText(name) ? name.trim() : null;
        return PageResponse.from(studentRepository
                .search(nameFilter, rollNumber, classId, sectionId, status, pageable)
                .map(StudentMapper::toResponse));
    }

    /** @CachePut: always runs the method AND overwrites the cached value with the new result. */
    @Override
    @Transactional
    @CachePut(cacheNames = CacheNames.STUDENTS, key = "#id")
    public StudentResponse update(Long id, UpdateStudentRequest request) {
        Student student = findWithDetails(id);

        if (hasText(request.email()) && studentRepository.existsByEmailAndIdNot(request.email().trim(), id)) {
            throw new DuplicateResourceException("A student with email '" + request.email() + "' already exists");
        }
        Section section = Objects.equals(student.getSection().getId(), request.sectionId())
                ? student.getSection()
                : findSection(request.sectionId());
        if (studentRepository.existsBySectionIdAndRollNumberAndIdNot(section.getId(), request.rollNumber(), id)) {
            throw new DuplicateResourceException("Roll number " + request.rollNumber() + " is already used in this section");
        }
        boolean movingIntoSection = !Objects.equals(student.getSection().getId(), section.getId())
                || (student.getStatus() != StudentStatus.ACTIVE && request.status() == StudentStatus.ACTIVE);
        if (movingIntoSection && request.status() == StudentStatus.ACTIVE) {
            ensureSectionHasSpace(section);
        }

        StudentMapper.updateEntity(student, request, section);
        // No save() call needed: the entity is "managed" inside the transaction,
        // so Hibernate detects the changes (dirty checking) and issues an UPDATE on commit.
        // We flush here so the timestamps are populated for the response.
        studentRepository.flush();
        return StudentMapper.toResponse(student);
    }

    /** @CacheEvict: removes the entry so the next read goes to MySQL. */
    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.STUDENTS, key = "#id")
    public void delete(Long id) {
        Student student = studentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student", id));
        User user = student.getUser();
        studentRepository.delete(student);
        // flush now so a foreign-key error (student has fees / book issues) surfaces here
        // as a clear 409 instead of at commit time
        studentRepository.flush();
        if (user != null) {
            userRepository.delete(user);
        }
        log.info("Deleted student id={}", id);
    }

    // ---------------------------------------------------------------- helpers

    private Student findWithDetails(Long id) {
        return studentRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Student", id));
    }

    private Section findSection(Long sectionId) {
        return sectionRepository.findWithDetailsById(sectionId)
                .orElseThrow(() -> new ResourceNotFoundException("Section", sectionId));
    }

    private void ensureSectionHasSpace(Section section) {
        long current = studentRepository.countBySectionIdAndStatus(section.getId(), StudentStatus.ACTIVE);
        if (current >= section.getCapacity()) {
            throw new BusinessRuleException("Section " + section.getSchoolClass().getName() + " - " + section.getName()
                    + " is full (capacity " + section.getCapacity() + ")");
        }
    }

    private User createLoginIfRequested(CreateStudentRequest request) {
        if (!hasText(request.username())) {
            return null;
        }
        if (!hasText(request.password())) {
            throw new BadRequestException("A password is required when a username is provided");
        }
        if (!hasText(request.email())) {
            throw new BadRequestException("An email is required to create a student login account");
        }
        return userService.createAccount(request.username().trim(), request.email().trim(),
                request.password(), RoleName.STUDENT);
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
