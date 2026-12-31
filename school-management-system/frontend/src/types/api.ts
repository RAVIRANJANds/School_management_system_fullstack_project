/** Shapes shared by every API call - they mirror the Spring Boot DTOs. */

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface ApiErrorBody {
  success: false;
  status: number;
  error: string;
  message: string;
  path: string;
  fieldErrors?: Record<string, string>;
  timestamp: string;
}

export interface PageParams {
  page?: number;
  size?: number;
  sort?: string;
}

export type Role = 'ADMIN' | 'TEACHER' | 'STUDENT' | 'LIBRARIAN' | 'TRANSPORT_MANAGER';
