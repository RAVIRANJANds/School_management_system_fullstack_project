package com.school.management.service;

import com.school.management.dto.response.AuthResponse;

/** Internal result: the JSON body plus the raw refresh token the controller puts in a cookie. */
public record AuthResult(AuthResponse response, String refreshToken) {
}
