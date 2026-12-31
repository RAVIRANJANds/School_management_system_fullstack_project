package com.school.management.service;

import com.school.management.dto.request.CreateTeacherRequest;
import com.school.management.dto.request.UpdateTeacherRequest;
import com.school.management.dto.response.PageResponse;
import com.school.management.dto.response.TeacherResponse;
import com.school.management.dto.response.TeachingAssignmentResponse;
import com.school.management.dto.response.TimetableSlotResponse;
import com.school.management.enums.EmploymentStatus;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface TeacherService {

    TeacherResponse create(CreateTeacherRequest request);

    TeacherResponse getById(Long id);

    TeacherResponse getMyProfile();

    PageResponse<TeacherResponse> search(String name, EmploymentStatus status, Pageable pageable);

    TeacherResponse update(Long id, UpdateTeacherRequest request);

    void delete(Long id);

    List<TeachingAssignmentResponse> getAssignments(Long teacherId);

    List<TimetableSlotResponse> getSchedule(Long teacherId);
}
