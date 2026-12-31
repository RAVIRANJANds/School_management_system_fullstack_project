package com.school.management.service;

import com.school.management.dto.request.UpdateStudentRequest;
import com.school.management.entity.SchoolClass;
import com.school.management.entity.Section;
import com.school.management.entity.Student;
import com.school.management.enums.Gender;
import com.school.management.enums.StudentStatus;
import com.school.management.redis.CacheNames;
import com.school.management.repository.SectionRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.repository.UserRepository;
import com.school.management.service.impl.StudentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

/**
 * Tests the CACHING BEHAVIOUR of the annotations (@Cacheable/@CachePut/@CacheEvict)
 * with a tiny Spring context. An in-memory cache manager stands in for Redis:
 * the annotations work identically, only the storage differs.
 */
@SpringJUnitConfig(StudentCacheTest.Config.class)
class StudentCacheTest {

    @Configuration
    @EnableCaching
    @Import(StudentServiceImpl.class)
    static class Config {
        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager(CacheNames.STUDENTS);
        }
    }

    @MockitoBean
    StudentRepository studentRepository;
    @MockitoBean
    SectionRepository sectionRepository;
    @MockitoBean
    UserRepository userRepository;
    @MockitoBean
    UserService userService;
    @MockitoBean
    ApplicationEventPublisher eventPublisher;

    @Autowired
    StudentService studentService;
    @Autowired
    CacheManager cacheManager;

    private Student student;

    @BeforeEach
    void setUp() {
        cacheManager.getCache(CacheNames.STUDENTS).clear();
        SchoolClass c = new SchoolClass();
        c.setId(1L);
        c.setName("Grade 5");
        Section section = new Section();
        section.setId(10L);
        section.setName("A");
        section.setCapacity(40);
        section.setSchoolClass(c);
        student = new Student();
        student.setId(1L);
        student.setFirstName("Asha");
        student.setLastName("Verma");
        student.setSection(section);
        student.setStatus(StudentStatus.ACTIVE);
        when(studentRepository.findWithDetailsById(1L)).thenReturn(Optional.of(student));
    }

    @Test
    void secondReadIsServedFromCache() {
        studentService.getById(1L);   // MISS -> repository called
        studentService.getById(1L);   // HIT  -> repository NOT called
        studentService.getById(1L);   // HIT

        verify(studentRepository, times(1)).findWithDetailsById(1L);
        assertThat(cacheManager.getCache(CacheNames.STUDENTS).get(1L)).isNotNull();
    }

    @Test
    void updateRefreshesCachedValue() {
        studentService.getById(1L);
        UpdateStudentRequest update = new UpdateStudentRequest(1, "Asha", "Sharma", LocalDate.of(2015, 1, 1),
                Gender.FEMALE, null, null, null, "Guardian", "9876543210", 10L, StudentStatus.ACTIVE);

        studentService.update(1L, update);                  // @CachePut stores the new value
        var cached = studentService.getById(1L);            // served from cache

        assertThat(cached.lastName()).isEqualTo("Sharma");
        verify(studentRepository, times(2)).findWithDetailsById(1L); // getById miss + update load
    }

    @Test
    void deleteEvictsCacheEntry() {
        studentService.getById(1L);
        when(studentRepository.findById(1L)).thenReturn(Optional.of(student));

        studentService.delete(1L);                          // @CacheEvict

        assertThat(cacheManager.getCache(CacheNames.STUDENTS).get(1L)).isNull();
    }
}
