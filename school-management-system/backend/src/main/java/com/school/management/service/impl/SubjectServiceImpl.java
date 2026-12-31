package com.school.management.service.impl;

import com.school.management.dto.request.SubjectRequest;
import com.school.management.dto.response.SubjectResponse;
import com.school.management.entity.Subject;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.mapper.AcademicMapper;
import com.school.management.redis.CacheNames;
import com.school.management.repository.SubjectRepository;
import com.school.management.service.SubjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SubjectServiceImpl implements SubjectService {

    private final SubjectRepository subjectRepository;

    @Override
    @Transactional(readOnly = true)
    @Cacheable(cacheNames = CacheNames.SUBJECTS, key = "'all'")
    public List<SubjectResponse> getAll() {
        return subjectRepository.findAllByOrderByNameAsc().stream().map(AcademicMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public SubjectResponse getById(Long id) {
        return AcademicMapper.toResponse(find(id));
    }

    @Override
    @Transactional
    @CacheEvict(cacheNames = CacheNames.SUBJECTS, allEntries = true)
    public SubjectResponse create(SubjectRequest request) {
        String code = request.code().trim().toUpperCase();
        if (subjectRepository.existsByCode(code)) {
            throw new DuplicateResourceException("Subject code '" + code + "' already exists");
        }
        Subject s = new Subject();
        s.setCode(code);
        s.setName(request.name().trim());
        s.setDescription(request.description());
        return AcademicMapper.toResponse(subjectRepository.save(s));
    }

    /** @Caching groups several cache annotations: subject names also appear inside class responses. */
    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheNames.SUBJECTS, allEntries = true),
            @CacheEvict(cacheNames = CacheNames.CLASSES, allEntries = true)})
    public SubjectResponse update(Long id, SubjectRequest request) {
        Subject s = find(id);
        String code = request.code().trim().toUpperCase();
        if (subjectRepository.existsByCodeAndIdNot(code, id)) {
            throw new DuplicateResourceException("Subject code '" + code + "' already exists");
        }
        s.setCode(code);
        s.setName(request.name().trim());
        s.setDescription(request.description());
        return AcademicMapper.toResponse(s);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheNames.SUBJECTS, allEntries = true),
            @CacheEvict(cacheNames = CacheNames.CLASSES, allEntries = true)})
    public void delete(Long id) {
        subjectRepository.delete(find(id));
        subjectRepository.flush(); // still used by teaching assignments -> 409
    }

    private Subject find(Long id) {
        return subjectRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Subject", id));
    }
}
