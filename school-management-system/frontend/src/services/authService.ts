import { api, unwrap } from './apiClient';
import type { ApiResponse } from '../types/api';
import type { AuthResponse, UserInfo } from '../types/models';

export const authService = {
  login: (username: string, password: string) =>
    unwrap(api.post<ApiResponse<AuthResponse>>('/auth/login', { username, password })),
  logout: () => api.post('/auth/logout'),
  me: () => unwrap(api.get<ApiResponse<UserInfo>>('/auth/me')),
  changePassword: (currentPassword: string, newPassword: string) =>
    api.put('/auth/password', { currentPassword, newPassword }),
};
