import type { Role } from '../types/api';

export const ALL_ROLES: Role[] = ['ADMIN', 'TEACHER', 'STUDENT', 'LIBRARIAN', 'TRANSPORT_MANAGER'];

export const STAFF: Role[] = ['ADMIN', 'TEACHER', 'LIBRARIAN', 'TRANSPORT_MANAGER'];

export const roleLabel: Record<Role, string> = {
  ADMIN: 'Administrator',
  TEACHER: 'Teacher',
  STUDENT: 'Student',
  LIBRARIAN: 'Librarian',
  TRANSPORT_MANAGER: 'Transport Manager',
};
