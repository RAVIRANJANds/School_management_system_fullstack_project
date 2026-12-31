import { api, cleanParams, unwrap } from './apiClient';
import type { ApiResponse, PageParams, PageResponse } from '../types/api';
import type { EmploymentStatus, Teacher, TeachingAssignment, TimetableSlot } from '../types/models';

export interface TeacherPayload {
  employeeCode?: string;
  firstName: string;
  lastName: string;
  email: string;
  phone?: string;
  gender?: string;
  qualification?: string;
  specialization?: string;
  joiningDate?: string;
  status?: EmploymentStatus;
  username?: string;
  password?: string;
}

export const teacherService = {
  search: (filters: PageParams & { name?: string; status?: EmploymentStatus }) =>
    unwrap(api.get<ApiResponse<PageResponse<Teacher>>>('/teachers', { params: cleanParams(filters) })),
  get: (id: number) => unwrap(api.get<ApiResponse<Teacher>>(`/teachers/${id}`)),
  me: () => unwrap(api.get<ApiResponse<Teacher>>('/teachers/me')),
  create: (payload: TeacherPayload) => unwrap(api.post<ApiResponse<Teacher>>('/teachers', payload)),
  update: (id: number, payload: TeacherPayload) => unwrap(api.put<ApiResponse<Teacher>>(`/teachers/${id}`, payload)),
  remove: (id: number) => api.delete(`/teachers/${id}`),
  assignments: (id: number) => unwrap(api.get<ApiResponse<TeachingAssignment[]>>(`/teachers/${id}/assignments`)),
  schedule: (id: number) => unwrap(api.get<ApiResponse<TimetableSlot[]>>(`/teachers/${id}/schedule`)),
};
