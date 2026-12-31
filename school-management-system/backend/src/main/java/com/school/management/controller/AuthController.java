package com.school.management.controller;

import com.school.management.dto.request.ChangePasswordRequest;
import com.school.management.dto.request.LoginRequest;
import com.school.management.dto.response.ApiResponse;
import com.school.management.dto.response.AuthResponse;
import com.school.management.dto.response.UserInfoResponse;
import com.school.management.security.JwtProperties;
import com.school.management.service.AuthResult;
import com.school.management.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

/**
 * @RestController = @Controller + @ResponseBody: every return value is written
 * as JSON. @RequestMapping sets the common URL prefix for all methods.
 * Controllers stay thin: validate input, call the service, shape the HTTP response.
 */
@Tag(name = "Authentication")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String COOKIE_PATH = "/api/v1/auth";

    private final AuthService authService;
    private final JwtProperties jwtProperties;

    @Operation(summary = "Log in; returns an access token and sets the refresh-token cookie")
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResult result = authService.login(request);
        return withRefreshCookie(result, "Login successful");
    }

    @Operation(summary = "Exchange the refresh-token cookie for a new access token")
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(
            @CookieValue(name = "${app.jwt.refresh-cookie-name}", required = false) String refreshToken) {
        AuthResult result = authService.refresh(refreshToken);
        return withRefreshCookie(result, "Token refreshed");
    }

    @Operation(summary = "Log out: revokes the refresh token and blocks the current access token")
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(
            @CookieValue(name = "${app.jwt.refresh-cookie-name}", required = false) String refreshToken,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        String accessToken = authorization != null && authorization.startsWith("Bearer ")
                ? authorization.substring(7) : null;
        authService.logout(refreshToken, accessToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString())
                .body(ApiResponse.message("Logged out"));
    }

    @Operation(summary = "Current user's profile and roles")
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserInfoResponse>> me() {
        return ResponseEntity.ok(ApiResponse.ok(authService.currentUser()));
    }

    @Operation(summary = "Change own password (logs out other sessions)")
    @PutMapping("/password")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(request);
        return ResponseEntity.ok(ApiResponse.message("Password changed"));
    }

    private ResponseEntity<ApiResponse<AuthResponse>> withRefreshCookie(AuthResult result, String message) {
        ResponseCookie cookie = cookie(result.refreshToken(), jwtProperties.refreshTokenExpiration());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(ApiResponse.ok(message, result.response()));
    }

    /**
     * HttpOnly  -> JavaScript cannot read it (protects against XSS token theft)
     * Secure    -> only sent over HTTPS (enable in production)
     * SameSite  -> not sent on cross-site requests (protects against CSRF)
     * Path      -> only sent to /api/v1/auth/*, not to every API call
     */
    private ResponseCookie cookie(String value, Duration maxAge) {
        return ResponseCookie.from(jwtProperties.refreshCookieName(), value)
                .httpOnly(true)
                .secure(jwtProperties.refreshCookieSecure())
                .sameSite("Strict")
                .path(COOKIE_PATH)
                .maxAge(maxAge)
                .build();
    }
}
