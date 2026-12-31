import { api, cleanParams, unwrap } from './apiClient';
import type { ApiResponse, PageParams, PageResponse } from '../types/api';
import type { Student, StudentStatus } from '../types/models';

export interface StudentFilters extends PageParams {
  name?: string;
  rollNumber?: number;
  classId?: number;
  sectionId?: number;
  status?: StudentStatus;
}

export interface StudentPayload {
  admissionNumber?: string;
  rollNumber: number;
  firstName: string;
  lastName: string;
  dateOfBirth: string;
  gender: string;
  email?: string;
  phone?: string;
  address?: string;
  guardianName: string;
  guardianPhone: string;
  admissionDate?: string;
  sectionId: number;
  status?: StudentStatus;
  username?: string;
  password?: string;
}

export const studentService = {
  search: (filters: StudentFilters) =>
    unwrap(api.get<ApiResponse<PageResponse<Student>>>('/students', { params: cleanParams(filters) })),
  get: (id: number) => unwrap(api.get<ApiResponse<Student>>(`/students/${id}`)),
  me: () => unwrap(api.get<ApiResponse<Student>>('/students/me')),
  create: (payload: StudentPayload) => unwrap(api.post<ApiResponse<Student>>('/students', payload)),
  update: (id: number, payload: StudentPayload) => unwrap(api.put<ApiResponse<Student>>(`/students/${id}`, payload)),
  remove: (id: number) => api.delete(`/students/${id}`),
};
