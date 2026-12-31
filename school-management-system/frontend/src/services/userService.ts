import { api, unwrap } from './apiClient';
import type { ApiResponse, PageParams, PageResponse, Role } from '../types/api';
import type { UserAccount } from '../types/models';

export const userService = {
  list: (params: PageParams) => unwrap(api.get<ApiResponse<PageResponse<UserAccount>>>('/users', { params })),
  create: (p: { username: string; email: string; password: string; roles: Role[] }) =>
    unwrap(api.post<ApiResponse<UserAccount>>('/users', p)),
  updateRoles: (id: number, roles: Role[]) => unwrap(api.put<ApiResponse<UserAccount>>(`/users/${id}/roles`, { roles })),
  setEnabled: (id: number, enabled: boolean) =>
    unwrap(api.patch<ApiResponse<UserAccount>>(`/users/${id}/status`, null, { params: { enabled } })),
};
