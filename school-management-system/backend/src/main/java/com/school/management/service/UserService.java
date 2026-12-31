package com.school.management.service;

import com.school.management.dto.request.CreateUserRequest;
import com.school.management.dto.request.UpdateUserRolesRequest;
import com.school.management.dto.response.PageResponse;
import com.school.management.dto.response.UserResponse;
import com.school.management.entity.User;
import com.school.management.enums.RoleName;
import org.springframework.data.domain.Pageable;

public interface UserService {

    UserResponse create(CreateUserRequest request);

    PageResponse<UserResponse> list(Pageable pageable);

    UserResponse updateRoles(Long id, UpdateUserRolesRequest request);

    UserResponse setEnabled(Long id, boolean enabled);

    /** Used by Student/Teacher services to create a linked login account. */
    User createAccount(String username, String email, String rawPassword, RoleName role);
}
