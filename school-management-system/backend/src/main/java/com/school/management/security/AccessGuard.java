package com.school.management.security;

import com.school.management.repository.FeePaymentRepository;
import com.school.management.repository.FeeRepository;
import com.school.management.repository.SectionRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.repository.TeacherRepository;
import com.school.management.repository.TeachingAssignmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Ownership checks used inside @PreAuthorize expressions, e.g.
 *   @PreAuthorize("hasRole('ADMIN') or @accessGuard.isOwnStudent(#studentId)")
 * Roles answer "what kind of user are you?"; these methods answer
 * "is this particular record yours?".
 */
@Component("accessGuard")
@RequiredArgsConstructor
public class AccessGuard {

    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final SectionRepository sectionRepository;
    private final TeachingAssignmentRepository assignmentRepository;
    private final FeeRepository feeRepository;
    private final FeePaymentRepository paymentRepository;

    /** True when the logged-in user is the STUDENT with this id. */
    public boolean isOwnStudent(Long studentId) {
        return SecurityUtils.currentUser()
                .filter(u -> u.hasRole("STUDENT"))
                .map(u -> studentRepository.existsByIdAndUserId(studentId, u.getId()))
                .orElse(false);
    }

    /** True when the logged-in user is the TEACHER with this id. */
    public boolean isSelfTeacher(Long teacherId) {
        return SecurityUtils.currentUser()
                .filter(u -> u.hasRole("TEACHER"))
                .flatMap(u -> teacherRepository.findByUserId(u.getId()))
                .map(t -> t.getId().equals(teacherId))
                .orElse(false);
    }

    /** True when the logged-in TEACHER is the class teacher of, or teaches a subject in, this section. */
    public boolean teachesSection(Long sectionId) {
        return SecurityUtils.currentUser()
                .filter(u -> u.hasRole("TEACHER"))
                .map(u -> sectionRepository.existsByIdAndClassTeacherUserId(sectionId, u.getId())
                        || assignmentRepository.existsBySectionIdAndTeacherUserId(sectionId, u.getId()))
                .orElse(false);
    }

    /** True when the logged-in STUDENT owns this fee (students may pay their own fees online). */
    public boolean ownsFee(Long feeId) {
        return SecurityUtils.currentUser()
                .filter(u -> u.hasRole("STUDENT"))
                .map(u -> feeRepository.existsByIdAndStudentUserId(feeId, u.getId()))
                .orElse(false);
    }

    /** True when the logged-in STUDENT made this payment (for viewing receipts). */
    public boolean ownsPayment(Long paymentId) {
        return SecurityUtils.currentUser()
                .filter(u -> u.hasRole("STUDENT"))
                .map(u -> paymentRepository.existsByIdAndFeeStudentUserId(paymentId, u.getId()))
                .orElse(false);
    }
}
