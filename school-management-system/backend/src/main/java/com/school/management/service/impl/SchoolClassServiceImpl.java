package com.school.management.service.impl;

import com.school.management.dto.request.AssignSubjectsRequest;
import com.school.management.dto.request.SchoolClassRequest;
import com.school.management.dto.request.SectionRequest;
import com.school.management.dto.response.SchoolClassResponse;
import com.school.management.dto.response.SectionResponse;
import com.school.management.entity.SchoolClass;
import com.school.management.entity.Section;
import com.school.management.entity.Subject;
import com.school.management.entity.Teacher;
import com.school.management.enums.StudentStatus;
import com.school.management.exception.BusinessRuleException;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.mapper.AcademicMapper;
import com.school.management.redis.CacheNames;
import com.school.management.repository.*;
import com.school.management.service.SchoolClassService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;

/**
 * Classes and sections change a few times a year but are read on almost every
 * screen (dropdowns, filters) - a perfect fit for caching. Every write method
 * evicts the whole "classes" cache so readers never see stale data.
 */
@Service
@RequiredArgsConstructor
public class SchoolClassServiceImpl implements SchoolClassService {

    private final SchoolClassRepository classRepository;
    private final SectionRepository sectionRepository;
    private final SubjectRepository subjectRepository;
    private final TeacherRepository teacherRepository;
    private final StudentRepository studentRepository;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheNames.CLASSES, key = "'all'")
    public List<SchoolClassResponse> getAll() {
        return classRepository.findAllWithDetails().stream().map(AcademicMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SchoolClassResponse getById(Long id) {
        return AcademicMapper.toResponse(findWithDetails(id));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.CLASSES, allEntries = true)
    public SchoolClassResponse create(SchoolClassRequest request) {
        if (classRepository.existsByNameAndAcademicYear(request.name().trim(), request.academicYear())) {
            throw new DuplicateResourceException("Class '" + request.name() + "' already exists for " + request.academicYear());
        }
        SchoolClass c = new SchoolClass();
        apply(c, request);
        return AcademicMapper.toResponse(classRepository.save(c));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.CLASSES, allEntries = true)
    public SchoolClassResponse update(Long id, SchoolClassRequest request) {
        SchoolClass c = findWithDetails(id);
        if (classRepository.existsByNameAndAcademicYearAndIdNot(request.name().trim(), request.academicYear(), id)) {
            throw new DuplicateResourceException("Class '" + request.name() + "' already exists for " + request.academicYear());
        }
        apply(c, request);
        return AcademicMapper.toResponse(c);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.CLASSES, allEntries = true)
    public void delete(Long id) {
        SchoolClass c = findWithDetails(id);
        if (!c.getSections().isEmpty()) {
            throw new BusinessRuleException("Delete the sections of this class first");
        }
        classRepository.delete(c);
        classRepository.flush();
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.CLASSES, allEntries = true)
    public SchoolClassResponse assignSubjects(Long classId, AssignSubjectsRequest request) {
        SchoolClass c = findWithDetails(classId);
        List<Subject> subjects = subjectRepository.findAllById(request.subjectIds());
        if (subjects.size() != request.subjectIds().size()) {
            throw new ResourceNotFoundException("One or more subject ids do not exist");
        }
        // Hibernate compares the new set with the old one and inserts/deletes rows in class_subjects
        c.setSubjects(new HashSet<>(subjects));
        return AcademicMapper.toResponse(c);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SectionResponse> getSections(Long classId) {
        if (!classRepository.existsById(classId)) {
            throw new ResourceNotFoundException("Class", classId);
        }
        return sectionRepository.findBySchoolClassIdOrderByNameAsc(classId).stream()
                .map(AcademicMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SectionResponse getSection(Long sectionId) {
        return AcademicMapper.toResponse(findSection(sectionId));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.CLASSES, allEntries = true)
    public SectionResponse addSection(Long classId, SectionRequest request) {
        SchoolClass c = classRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Class", classId));
        String name = request.name().trim().toUpperCase();
        if (sectionRepository.existsBySchoolClassIdAndName(classId, name)) {
            throw new DuplicateResourceException("Section " + name + " already exists in " + c.getName());
        }
        Section s = new Section();
        s.setSchoolClass(c);
        s.setName(name);
        s.setCapacity(request.capacity());
        s.setRoomNumber(request.roomNumber());
        s.setClassTeacher(findTeacherOrNull(request.classTeacherId()));
        return AcademicMapper.toResponse(sectionRepository.save(s));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.CLASSES, allEntries = true)
    public SectionResponse updateSection(Long sectionId, SectionRequest request) {
        Section s = findSection(sectionId);
        String name = request.name().trim().toUpperCase();
        if (sectionRepository.existsBySchoolClassIdAndNameAndIdNot(s.getSchoolClass().getId(), name, sectionId)) {
            throw new DuplicateResourceException("Section " + name + " already exists in " + s.getSchoolClass().getName());
        }
        long enrolled = studentRepository.countBySectionIdAndStatus(sectionId, StudentStatus.ACTIVE);
        if (request.capacity() < enrolled) {
            throw new BusinessRuleException("Capacity cannot be below the " + enrolled + " students already enrolled");
        }
        s.setName(name);
        s.setCapacity(request.capacity());
        s.setRoomNumber(request.roomNumber());
        s.setClassTeacher(findTeacherOrNull(request.classTeacherId()));
        return AcademicMapper.toResponse(s);
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.CLASSES, allEntries = true)
    public void deleteSection(Long sectionId) {
        Section s = findSection(sectionId);
        sectionRepository.delete(s);
        sectionRepository.flush(); // students still in the section -> FK error -> 409
    }

    // ---------------------------------------------------------------- helpers

    private void apply(SchoolClass c, SchoolClassRequest request) {
        c.setName(request.name().trim());
        c.setGradeLevel(request.gradeLevel());
        c.setAcademicYear(request.academicYear());
        c.setDescription(request.description());
    }

    private SchoolClass findWithDetails(Long id) {
        return classRepository.findWithDetailsById(id).orElseThrow(() -> new ResourceNotFoundException("Class", id));
    }

    private Section findSection(Long id) {
        return sectionRepository.findWithDetailsById(id).orElseThrow(() -> new ResourceNotFoundException("Section", id));
    }

    private Teacher findTeacherOrNull(Long teacherId) {
        if (teacherId == null) {
            return null;
        }
        return teacherRepository.findById(teacherId)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher", teacherId));
    }
}
