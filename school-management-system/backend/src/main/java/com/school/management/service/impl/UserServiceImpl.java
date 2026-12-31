package com.school.management.service.impl;

import com.school.management.dto.request.CreateUserRequest;
import com.school.management.dto.request.UpdateUserRolesRequest;
import com.school.management.dto.response.PageResponse;
import com.school.management.dto.response.UserResponse;
import com.school.management.entity.Role;
import com.school.management.entity.User;
import com.school.management.enums.RoleName;
import com.school.management.exception.BusinessRuleException;
import com.school.management.exception.DuplicateResourceException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.mapper.UserMapper;
import com.school.management.repository.RefreshTokenRepository;
import com.school.management.repository.RoleRepository;
import com.school.management.repository.UserRepository;
import com.school.management.security.SecurityUtils;
import com.school.management.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public UserResponse create(CreateUserRequest request) {
        User user = newUser(request.username(), request.email(), request.password(), request.roles());
        log.info("Created user '{}' with roles {}", user.getUsername(), request.roles());
        return UserMapper.toResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(Pageable pageable) {
        return PageResponse.from(userRepository.findAll(pageable).map(UserMapper::toResponse));
    }

    @Override
    @Transactional
    public UserResponse updateRoles(Long id, UpdateUserRolesRequest request) {
        User user = find(id);
        if (isCurrentUser(id) && !request.roles().contains(RoleName.ADMIN)) {
            throw new BusinessRuleException("You cannot remove the ADMIN role from your own account");
        }
        user.setRoles(resolveRoles(request.roles()));
        refreshTokenRepository.revokeAllForUser(id); // force re-login so new roles take effect
        return UserMapper.toResponse(user);
    }

    @Override
    @Transactional
    public UserResponse setEnabled(Long id, boolean enabled) {
        User user = find(id);
        if (isCurrentUser(id) && !enabled) {
            throw new BusinessRuleException("You cannot disable your own account");
        }
        user.setEnabled(enabled);
        if (!enabled) {
            refreshTokenRepository.revokeAllForUser(id);
        }
        return UserMapper.toResponse(user);
    }

    @Override
    @Transactional
    public User createAccount(String username, String email, String rawPassword, RoleName role) {
        return newUser(username, email, rawPassword, Set.of(role));
    }

    private User newUser(String username, String email, String rawPassword, Set<RoleName> roles) {
        if (userRepository.existsByUsername(username)) {
            throw new DuplicateResourceException("Username '" + username + "' is already taken");
        }
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("A user account with email '" + email + "' already exists");
        }
        User user = new User();
        user.setUsername(username.trim());
        user.setEmail(email.trim());
        user.setPasswordHash(passwordEncoder.encode(rawPassword)); // never store plain text
        user.setRoles(resolveRoles(roles));
        return userRepository.save(user);
    }

    private Set<Role> resolveRoles(Set<RoleName> names) {
        return names.stream()
                .map(name -> roleRepository.findByName(name)
                        .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + name)))
                .collect(Collectors.toCollection(HashSet::new));
    }

    private User find(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    private boolean isCurrentUser(Long id) {
        return SecurityUtils.currentUser().map(u -> u.getId().equals(id)).orElse(false);
    }
}
