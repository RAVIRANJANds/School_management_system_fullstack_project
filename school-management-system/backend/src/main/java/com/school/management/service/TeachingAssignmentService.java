package com.school.management.service;

import com.school.management.dto.request.TeachingAssignmentRequest;
import com.school.management.dto.request.TimetableSlotRequest;
import com.school.management.dto.response.TeachingAssignmentResponse;
import com.school.management.dto.response.TimetableSlotResponse;

import java.util.List;

public interface TeachingAssignmentService {

    TeachingAssignmentResponse assign(TeachingAssignmentRequest request);

    List<TeachingAssignmentResponse> getBySection(Long sectionId);

    void unassign(Long assignmentId);

    TimetableSlotResponse addSlot(TimetableSlotRequest request);

    List<TimetableSlotResponse> getSectionTimetable(Long sectionId);

    void deleteSlot(Long slotId);
}
