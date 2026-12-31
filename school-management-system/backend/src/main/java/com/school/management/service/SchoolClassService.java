package com.school.management.service;

import com.school.management.dto.request.AssignSubjectsRequest;
import com.school.management.dto.request.SchoolClassRequest;
import com.school.management.dto.request.SectionRequest;
import com.school.management.dto.response.SchoolClassResponse;
import com.school.management.dto.response.SectionResponse;

import java.util.List;

public interface SchoolClassService {

    List<SchoolClassResponse> getAll();

    SchoolClassResponse getById(Long id);

    SchoolClassResponse create(SchoolClassRequest request);

    SchoolClassResponse update(Long id, SchoolClassRequest request);

    void delete(Long id);

    SchoolClassResponse assignSubjects(Long classId, AssignSubjectsRequest request);

    List<SectionResponse> getSections(Long classId);

    SectionResponse getSection(Long sectionId);

    SectionResponse addSection(Long classId, SectionRequest request);

    SectionResponse updateSection(Long sectionId, SectionRequest request);

    void deleteSection(Long sectionId);
}
