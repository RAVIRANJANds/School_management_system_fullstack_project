import { api, cleanParams, unwrap } from './apiClient';
import type { ApiResponse, PageParams, PageResponse } from '../types/api';
import type { AttendanceRecord, AttendanceStatus, DailyAttendance, MonthlyReport } from '../types/models';

export interface StudentEntry {
  studentId: number;
  status: AttendanceStatus;
  remarks?: string;
}

export interface TeacherEntry {
  teacherId: number;
  status: AttendanceStatus;
  remarks?: string;
}

export const attendanceService = {
  markStudents: (sectionId: number, date: string, entries: StudentEntry[]) =>
    unwrap(api.post<ApiResponse<DailyAttendance>>('/attendance/students', { sectionId, date, entries })),
  dailyStudents: (sectionId: number, date: string) =>
    unwrap(api.get<ApiResponse<DailyAttendance>>('/attendance/students/daily', { params: { sectionId, date } })),
  studentHistory: (studentId: number, params: PageParams & { from?: string; to?: string }) =>
    unwrap(api.get<ApiResponse<PageResponse<AttendanceRecord>>>(`/attendance/students/${studentId}/history`,
      { params: cleanParams(params) })),
  monthlyStudents: (sectionId: number, year: number, month: number) =>
    unwrap(api.get<ApiResponse<MonthlyReport>>('/attendance/students/report/monthly', { params: { sectionId, year, month } })),

  markTeachers: (date: string, entries: TeacherEntry[]) =>
    unwrap(api.post<ApiResponse<DailyAttendance>>('/attendance/teachers', { date, entries })),
  dailyTeachers: (date: string) =>
    unwrap(api.get<ApiResponse<DailyAttendance>>('/attendance/teachers/daily', { params: { date } })),
  monthlyTeachers: (year: number, month: number) =>
    unwrap(api.get<ApiResponse<MonthlyReport>>('/attendance/teachers/report/monthly', { params: { year, month } })),
};
