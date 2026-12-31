package com.school.management.mapper;

import com.school.management.dto.request.CreateTeacherRequest;
import com.school.management.dto.request.UpdateTeacherRequest;
import com.school.management.dto.response.TeacherResponse;
import com.school.management.entity.Teacher;
import com.school.management.entity.User;
import org.hibernate.Hibernate;

public final class TeacherMapper {

    private TeacherMapper() {
    }

    public static Teacher toEntity(CreateTeacherRequest req) {
        Teacher t = new Teacher();
        t.setEmployeeCode(req.employeeCode().trim());
        t.setFirstName(req.firstName().trim());
        t.setLastName(req.lastName().trim());
        t.setEmail(req.email().trim());
        t.setPhone(req.phone());
        t.setGender(req.gender());
        t.setQualification(req.qualification());
        t.setSpecialization(req.specialization());
        t.setJoiningDate(req.joiningDate());
        return t;
    }

    public static void updateEntity(Teacher t, UpdateTeacherRequest req) {
        t.setFirstName(req.firstName().trim());
        t.setLastName(req.lastName().trim());
        t.setEmail(req.email().trim());
        t.setPhone(req.phone());
        t.setGender(req.gender());
        t.setQualification(req.qualification());
        t.setSpecialization(req.specialization());
        t.setJoiningDate(req.joiningDate());
        t.setStatus(req.status());
    }

    public static TeacherResponse toResponse(Teacher t) {
        User user = t.getUser();
        String username = user != null && Hibernate.isInitialized(user) ? user.getUsername() : null;
        return new TeacherResponse(t.getId(), t.getEmployeeCode(), t.getFirstName(), t.getLastName(),
                t.getFullName(), t.getEmail(), t.getPhone(), t.getGender(), t.getQualification(),
                t.getSpecialization(), t.getJoiningDate(), t.getStatus(),
                user != null ? user.getId() : null, username, t.getCreatedAt(), t.getUpdatedAt());
    }
}
