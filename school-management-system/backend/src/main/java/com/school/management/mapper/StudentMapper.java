package com.school.management.mapper;

import com.school.management.dto.request.CreateStudentRequest;
import com.school.management.dto.request.UpdateStudentRequest;
import com.school.management.dto.response.StudentResponse;
import com.school.management.entity.Section;
import com.school.management.entity.Student;
import com.school.management.entity.User;
import org.hibernate.Hibernate;

import java.time.LocalDate;

/**
 * Converts between entities and DTOs. Written by hand (instead of a library
 * such as MapStruct) so you can see exactly what is copied where.
 */
public final class StudentMapper {

    private StudentMapper() {
    }

    public static Student toEntity(CreateStudentRequest req, Section section) {
        Student s = new Student();
        s.setAdmissionNumber(req.admissionNumber().trim());
        s.setRollNumber(req.rollNumber());
        s.setFirstName(req.firstName().trim());
        s.setLastName(req.lastName().trim());
        s.setDateOfBirth(req.dateOfBirth());
        s.setGender(req.gender());
        s.setEmail(blankToNull(req.email()));
        s.setPhone(req.phone());
        s.setAddress(req.address());
        s.setGuardianName(req.guardianName());
        s.setGuardianPhone(req.guardianPhone());
        s.setAdmissionDate(req.admissionDate() != null ? req.admissionDate() : LocalDate.now());
        s.setSection(section);
        return s;
    }

    public static void updateEntity(Student s, UpdateStudentRequest req, Section section) {
        s.setRollNumber(req.rollNumber());
        s.setFirstName(req.firstName().trim());
        s.setLastName(req.lastName().trim());
        s.setDateOfBirth(req.dateOfBirth());
        s.setGender(req.gender());
        s.setEmail(blankToNull(req.email()));
        s.setPhone(req.phone());
        s.setAddress(req.address());
        s.setGuardianName(req.guardianName());
        s.setGuardianPhone(req.guardianPhone());
        s.setSection(section);
        s.setStatus(req.status());
    }

    public static StudentResponse toResponse(Student s) {
        Section section = s.getSection();
        User user = s.getUser();
        // Only read the username if the user was already loaded - otherwise
        // calling user.getUsername() would trigger one extra query per student.
        String username = user != null && Hibernate.isInitialized(user) ? user.getUsername() : null;
        return new StudentResponse(
                s.getId(), s.getAdmissionNumber(), s.getRollNumber(),
                s.getFirstName(), s.getLastName(), s.getFullName(),
                s.getDateOfBirth(), s.getGender(), s.getEmail(), s.getPhone(), s.getAddress(),
                s.getGuardianName(), s.getGuardianPhone(), s.getAdmissionDate(),
                section.getId(), section.getName(),
                section.getSchoolClass().getId(), section.getSchoolClass().getName(),
                s.getStatus(), user != null ? user.getId() : null, username,
                s.getCreatedAt(), s.getUpdatedAt());
    }

    static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
