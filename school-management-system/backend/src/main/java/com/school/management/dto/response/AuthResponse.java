package com.school.management.dto.response;

/** The refresh token is NOT here - it travels only in an HttpOnly cookie. */
public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserInfoResponse user) {
}
