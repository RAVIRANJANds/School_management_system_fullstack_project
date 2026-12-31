package com.school.management.controller;

import com.school.management.config.CorsProperties;
import com.school.management.config.SecurityConfig;
import com.school.management.dto.response.PageResponse;
import com.school.management.dto.response.StudentResponse;
import com.school.management.enums.Gender;
import com.school.management.enums.StudentStatus;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.security.*;
import com.school.management.service.StudentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * @WebMvcTest starts only the web layer (controller + security + exception
 * handler) - no database. The service is a mock. This verifies URLs, JSON,
 * validation, HTTP status codes and role-based authorization.
 */
@WebMvcTest(StudentController.class)
@EnableConfigurationProperties({JwtProperties.class, CorsProperties.class})
@Import({SecurityConfig.class, JwtService.class, RestAuthenticationEntryPoint.class, RestAccessDeniedHandler.class})
class StudentControllerTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    JwtService jwtService;

    @MockitoBean
    StudentService studentService;
    @MockitoBean
    TokenDenylistService denylistService;
    @MockitoBean(name = "accessGuard")
    AccessGuard accessGuard;

    private static final String VALID_BODY = """
            {"admissionNumber":"ADM001","rollNumber":1,"firstName":"Asha","lastName":"Verma",
             "dateOfBirth":"2015-04-12","gender":"FEMALE","guardianName":"Mr Verma",
             "guardianPhone":"9876543210","sectionId":10}
            """;

    private StudentResponse sample() {
        return new StudentResponse(1L, "ADM001", 1, "Asha", "Verma", "Asha Verma", LocalDate.of(2015, 4, 12),
                Gender.FEMALE, null, null, null, "Mr Verma", "9876543210", LocalDate.now(), 10L, "A", 1L, "Grade 5",
                StudentStatus.ACTIVE, null, null, null, null);
    }

    @Test
    void requestWithoutTokenGets401() throws Exception {
        mvc.perform(get("/api/v1/students"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void invalidTokenGets401WithReason() throws Exception {
        mvc.perform(get("/api/v1/students").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Access token is invalid"));
    }

    @Test
    void realJwtIsAcceptedByTheFilter() throws Exception {
        String token = jwtService.generateAccessToken(new UserPrincipal(1L, "admin", "", true, Set.of("ADMIN")));
        when(studentService.search(any(), any(), any(), any(), any(), any()))
                .thenReturn(new PageResponse<>(List.of(sample()), 0, 20, 1, 1, true, true));

        mvc.perform(get("/api/v1/students").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].fullName").value("Asha Verma"))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCannotCreateStudents() throws Exception {
        mvc.perform(post("/api/v1/students").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
        verifyNoInteractions(studentService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCreatesStudent() throws Exception {
        when(studentService.create(any())).thenReturn(sample());

        mvc.perform(post("/api/v1/students").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.admissionNumber").value("ADM001"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void invalidBodyReturns400WithFieldErrors() throws Exception {
        mvc.perform(post("/api/v1/students").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rollNumber\":-1,\"email\":\"bad\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.firstName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.rollNumber").exists());
        verifyNoInteractions(studentService);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void duplicateReturns409() throws Exception {
        when(studentService.create(any())).thenThrow(new DuplicateResourceException("Admission number 'ADM001' already exists"));

        mvc.perform(post("/api/v1/students").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Admission number 'ADM001' already exists"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void unknownStudentReturns404() throws Exception {
        when(studentService.getById(99L)).thenThrow(new ResourceNotFoundException("Student", 99L));

        mvc.perform(get("/api/v1/students/99")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void studentCanReadOwnRecordOnly() throws Exception {
        when(accessGuard.isOwnStudent(eq(1L))).thenReturn(true);
        when(accessGuard.isOwnStudent(eq(2L))).thenReturn(false);
        when(studentService.getById(1L)).thenReturn(sample());

        mvc.perform(get("/api/v1/students/1")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/students/2")).andExpect(status().isForbidden());
    }
}
