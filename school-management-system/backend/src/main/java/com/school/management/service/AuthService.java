package com.school.management.service;

import com.school.management.dto.request.ChangePasswordRequest;
import com.school.management.dto.request.LoginRequest;
import com.school.management.dto.response.UserInfoResponse;

public interface AuthService {

    AuthResult login(LoginRequest request);

    AuthResult refresh(String rawRefreshToken);

    void logout(String rawRefreshToken, String accessToken);

    UserInfoResponse currentUser();

    void changePassword(ChangePasswordRequest request);
}
