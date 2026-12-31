package com.school.management.service;

import com.school.management.dto.request.SubjectRequest;
import com.school.management.dto.response.SubjectResponse;

import java.util.List;

public interface SubjectService {

    List<SubjectResponse> getAll();

    SubjectResponse getById(Long id);

    SubjectResponse create(SubjectRequest request);

    SubjectResponse update(Long id, SubjectRequest request);

    void delete(Long id);
}
