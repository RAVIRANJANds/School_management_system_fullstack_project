import { api, cleanParams, unwrap } from './apiClient';
import type { ApiResponse, PageParams, PageResponse } from '../types/api';
import type { AuditLog, DashboardStats, Notification } from '../types/models';

export const dashboardService = {
  stats: () => unwrap(api.get<ApiResponse<DashboardStats>>('/dashboard/stats')),
  notifications: (params: PageParams) =>
    unwrap(api.get<ApiResponse<PageResponse<Notification>>>('/notifications', { params })),
  markRead: (id: number) => unwrap(api.patch<ApiResponse<Notification>>(`/notifications/${id}/read`)),
  auditLogs: (params: PageParams & { eventType?: string }) =>
    unwrap(api.get<ApiResponse<PageResponse<AuditLog>>>('/audit-logs', { params: cleanParams(params) })),
};
