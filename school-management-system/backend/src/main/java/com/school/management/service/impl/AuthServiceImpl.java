package com.school.management.service.impl;

import com.school.management.dto.request.ChangePasswordRequest;
import com.school.management.dto.request.LoginRequest;
import com.school.management.dto.response.AuthResponse;
import com.school.management.dto.response.UserInfoResponse;
import com.school.management.entity.RefreshToken;
import com.school.management.entity.Student;
import com.school.management.entity.Teacher;
import com.school.management.entity.User;
import com.school.management.exception.BadRequestException;
import com.school.management.exception.ResourceNotFoundException;
import com.school.management.exception.UnauthorizedException;
import com.school.management.repository.RefreshTokenRepository;
import com.school.management.repository.StudentRepository;
import com.school.management.repository.TeacherRepository;
import com.school.management.repository.UserRepository;
import com.school.management.security.*;
import com.school.management.service.AuthResult;
import com.school.management.service.AuthService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Login flow:
 *  1. AuthenticationManager checks username + BCrypt password
 *  2. We issue a short-lived ACCESS token (JWT, sent in the JSON body, kept in memory by React)
 *  3. and a long-lived REFRESH token (random string, sent as HttpOnly cookie, hash stored in DB)
 * Refresh flow: the cookie is exchanged for a new access token AND a new refresh
 * token ("rotation"). Re-using an old refresh token means it was probably stolen,
 * so all sessions of that user are revoked.
 *
 * @Service marks this class as a business-logic bean.
 * @RequiredArgsConstructor (Lombok) generates a constructor for the final fields;
 * Spring injects the dependencies through it (constructor injection - preferred
 * over @Autowired on fields because dependencies are explicit and testable).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final TokenDenylistService denylistService;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public AuthResult login(LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        UserPrincipal principal = (UserPrincipal) auth.getPrincipal();
        log.info("User '{}' logged in", principal.getUsername());
        return issueTokens(userRepository.getReferenceById(principal.getId()), principal);
    }

    @Override
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResult refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedException("Refresh token is missing");
        }
        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash(rawRefreshToken))
                .orElseThrow(() -> new UnauthorizedException("Refresh token is invalid"));

        if (stored.isRevoked()) {
            // Token reuse detected: revoke every session of this user (commits thanks to noRollbackFor)
            refreshTokenRepository.revokeAllForUser(stored.getUser().getId());
            log.warn("Refresh token reuse detected for user id {}", stored.getUser().getId());
            throw new UnauthorizedException("Refresh token has been revoked. Please log in again");
        }
        if (stored.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new UnauthorizedException("Session expired. Please log in again");
        }
        User user = stored.getUser();
        if (!user.isEnabled()) {
            throw new UnauthorizedException("Account is disabled");
        }
        stored.setRevoked(true); // rotation: each refresh token works only once
        return issueTokens(user, UserPrincipal.from(user));
    }

    @Override
    @Transactional
    public void logout(String rawRefreshToken, String accessToken) {
        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            refreshTokenRepository.findByTokenHash(hash(rawRefreshToken))
                    .ifPresent(token -> token.setRevoked(true));
        }
        if (accessToken != null && !accessToken.isBlank()) {
            try {
                Claims claims = jwtService.parse(accessToken);
                denylistService.deny(claims.getId(), claims.getExpiration().toInstant());
            } catch (JwtException | IllegalArgumentException ignored) {
                // expired or invalid token - nothing to revoke
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public UserInfoResponse currentUser() {
        UserPrincipal principal = SecurityUtils.currentUser()
                .orElseThrow(() -> new UnauthorizedException("Not authenticated"));
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User", principal.getId()));
        return toUserInfo(user, principal);
    }

    @Override
    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        UserPrincipal principal = SecurityUtils.currentUser()
                .orElseThrow(() -> new UnauthorizedException("Not authenticated"));
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User", principal.getId()));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (request.currentPassword().equals(request.newPassword())) {
            throw new BadRequestException("New password must be different from the current password");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        refreshTokenRepository.revokeAllForUser(user.getId()); // log out other devices
    }

    // ---------------------------------------------------------------- helpers

    private AuthResult issueTokens(User user, UserPrincipal principal) {
        String accessToken = jwtService.generateAccessToken(principal);

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String rawRefresh = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(hash(rawRefresh));
        refreshToken.setExpiresAt(LocalDateTime.now().plus(jwtProperties.refreshTokenExpiration()));
        refreshTokenRepository.save(refreshToken);

        User loaded = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User", principal.getId()));
        AuthResponse body = new AuthResponse(accessToken, "Bearer", jwtService.accessTokenTtlSeconds(),
                toUserInfo(loaded, principal));
        return new AuthResult(body, rawRefresh);
    }

    private UserInfoResponse toUserInfo(User user, UserPrincipal principal) {
        Optional<Student> student = studentRepository.findByUserId(user.getId());
        Optional<Teacher> teacher = teacherRepository.findByUserId(user.getId());
        String displayName = student.map(Student::getFullName)
                .or(() -> teacher.map(Teacher::getFullName))
                .orElse(user.getUsername());
        return new UserInfoResponse(user.getId(), user.getUsername(), user.getEmail(), principal.getRoles(),
                student.map(Student::getId).orElse(null), teacher.map(Teacher::getId).orElse(null), displayName);
    }

    static String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
