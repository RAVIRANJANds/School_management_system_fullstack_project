package com.school.management.service;

import com.school.management.dto.request.CreateStudentRequest;
import com.school.management.dto.request.UpdateStudentRequest;
import com.school.management.dto.response.PageResponse;
import com.school.management.dto.response.StudentResponse;
import com.school.management.enums.StudentStatus;
import org.springframework.data.domain.Pageable;

/**
 * Why an interface? Controllers depend on this contract, not on the
 * implementation - which makes the controller easy to test with a mock and
 * keeps the "what" separate from the "how".
 */
public interface StudentService {

    StudentResponse create(CreateStudentRequest request);

    StudentResponse getById(Long id);

    StudentResponse getMyProfile();

    PageResponse<StudentResponse> search(String name, Integer rollNumber, Long classId, Long sectionId,
                                         StudentStatus status, Pageable pageable);

    StudentResponse update(Long id, UpdateStudentRequest request);

    void delete(Long id);
}
