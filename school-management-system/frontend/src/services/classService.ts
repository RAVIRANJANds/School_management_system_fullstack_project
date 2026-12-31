import { api, unwrap } from './apiClient';
import type { ApiResponse, PageParams, PageResponse } from '../types/api';
import type { SchoolClass, Section, Student, Subject, TeachingAssignment, TimetableSlot } from '../types/models';

export interface ClassPayload {
  name: string;
  gradeLevel: number;
  academicYear: string;
  description?: string;
}

export interface SectionPayload {
  name: string;
  capacity: number;
  roomNumber?: string;
  classTeacherId?: number;
}

export interface SubjectPayload {
  code: string;
  name: string;
  description?: string;
}

export const classService = {
  list: () => unwrap(api.get<ApiResponse<SchoolClass[]>>('/classes')),
  get: (id: number) => unwrap(api.get<ApiResponse<SchoolClass>>(`/classes/${id}`)),
  create: (p: ClassPayload) => unwrap(api.post<ApiResponse<SchoolClass>>('/classes', p)),
  update: (id: number, p: ClassPayload) => unwrap(api.put<ApiResponse<SchoolClass>>(`/classes/${id}`, p)),
  remove: (id: number) => api.delete(`/classes/${id}`),
  assignSubjects: (id: number, subjectIds: number[]) =>
    unwrap(api.put<ApiResponse<SchoolClass>>(`/classes/${id}/subjects`, { subjectIds })),

  addSection: (classId: number, p: SectionPayload) =>
    unwrap(api.post<ApiResponse<Section>>(`/classes/${classId}/sections`, p)),
  updateSection: (id: number, p: SectionPayload) => unwrap(api.put<ApiResponse<Section>>(`/sections/${id}`, p)),
  removeSection: (id: number) => api.delete(`/sections/${id}`),
  sectionStudents: (id: number, params: PageParams = { size: 100 }) =>
    unwrap(api.get<ApiResponse<PageResponse<Student>>>(`/sections/${id}/students`, { params })),
  sectionAssignments: (id: number) => unwrap(api.get<ApiResponse<TeachingAssignment[]>>(`/sections/${id}/assignments`)),
  sectionTimetable: (id: number) => unwrap(api.get<ApiResponse<TimetableSlot[]>>(`/sections/${id}/timetable`)),

  subjects: () => unwrap(api.get<ApiResponse<Subject[]>>('/subjects')),
  createSubject: (p: SubjectPayload) => unwrap(api.post<ApiResponse<Subject>>('/subjects', p)),
  updateSubject: (id: number, p: SubjectPayload) => unwrap(api.put<ApiResponse<Subject>>(`/subjects/${id}`, p)),
  removeSubject: (id: number) => api.delete(`/subjects/${id}`),

  assignTeacher: (p: { teacherId: number; sectionId: number; subjectId: number }) =>
    unwrap(api.post<ApiResponse<TeachingAssignment>>('/teaching-assignments', p)),
  unassignTeacher: (id: number) => api.delete(`/teaching-assignments/${id}`),
  addSlot: (p: { assignmentId: number; dayOfWeek: string; startTime: string; endTime: string }) =>
    unwrap(api.post<ApiResponse<TimetableSlot>>('/timetable-slots', p)),
  removeSlot: (id: number) => api.delete(`/timetable-slots/${id}`),
};
