package com.school.management.service;

import com.school.management.dto.request.CreateStudentRequest;
import com.school.management.dto.response.StudentResponse;
import com.school.management.entity.SchoolClass;
import com.school.management.entity.Section;
import com.school.management.entity.Student;
import com.school.management.enums.Gender;
import com.school.management.enums.StudentStatus;
import com.school.management.exception.BusinessRuleException;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.kafka.event.StudentRegisteredEvent;
import com.school.management.repository.SectionRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.repository.UserRepository;
import com.school.management.service.impl.StudentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Service unit test with Mockito: the repositories are fake objects ("mocks")
 * whose answers we script with when(...).thenReturn(...). This tests the
 * business logic alone, without a database.
 */
@ExtendWith(MockitoExtension.class)
class StudentServiceImplTest {

    @Mock
    private StudentRepository studentRepository;
    @Mock
    private SectionRepository sectionRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private UserService userService;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private StudentServiceImpl service;

    private Section section;

    @BeforeEach
    void setUp() {
        SchoolClass c = new SchoolClass();
        c.setId(1L);
        c.setName("Grade 5");
        section = new Section();
        section.setId(10L);
        section.setName("A");
        section.setCapacity(40);
        section.setSchoolClass(c);
    }

    private CreateStudentRequest request() {
        return new CreateStudentRequest("ADM001", 1, "Asha", "Verma", LocalDate.of(2015, 4, 12), Gender.FEMALE,
                "asha@school.test", null, null, "Mr Verma", "9876543210", null, 10L, null, null);
    }

    @Test
    void registersStudentAndPublishesEvent() {
        when(sectionRepository.findWithDetailsById(10L)).thenReturn(Optional.of(section));
        when(studentRepository.countBySectionIdAndStatus(10L, StudentStatus.ACTIVE)).thenReturn(5L);
        when(studentRepository.save(any(Student.class))).thenAnswer(inv -> {
            Student s = inv.getArgument(0);
            s.setId(99L);
            return s;
        });

        StudentResponse response = service.create(request());

        assertThat(response.id()).isEqualTo(99L);
        assertThat(response.fullName()).isEqualTo("Asha Verma");
        assertThat(response.className()).isEqualTo("Grade 5");

        ArgumentCaptor<Object> event = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(event.capture());
        assertThat(event.getValue()).isInstanceOf(StudentRegisteredEvent.class);
        assertThat(((StudentRegisteredEvent) event.getValue()).studentId()).isEqualTo(99L);
    }

    @Test
    void rejectsDuplicateAdmissionNumber() {
        when(studentRepository.existsByAdmissionNumber("ADM001")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request()))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("ADM001");
        verify(studentRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void rejectsDuplicateRollNumberInSection() {
        when(sectionRepository.findWithDetailsById(10L)).thenReturn(Optional.of(section));
        when(studentRepository.existsBySectionIdAndRollNumber(10L, 1)).thenReturn(true);

        assertThatThrownBy(() -> service.create(request())).isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void rejectsWhenSectionIsFull() {
        when(sectionRepository.findWithDetailsById(10L)).thenReturn(Optional.of(section));
        when(studentRepository.countBySectionIdAndStatus(10L, StudentStatus.ACTIVE)).thenReturn(40L);

        assertThatThrownBy(() -> service.create(request()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("full");
    }
}
