import { api, cleanParams, unwrap } from './apiClient';
import type { ApiResponse, PageParams, PageResponse } from '../types/api';
import type { Book, BookCategory, BookIssue } from '../types/models';

export interface BookFilters extends PageParams {
  title?: string;
  author?: string;
  isbn?: string;
  categoryId?: number;
  availableOnly?: boolean;
}

export interface BookPayload {
  isbn: string;
  title: string;
  author: string;
  publisher?: string;
  publishedYear?: number;
  categoryId?: number;
  totalCopies: number;
  shelfLocation?: string;
}

export const libraryService = {
  searchBooks: (f: BookFilters) =>
    unwrap(api.get<ApiResponse<PageResponse<Book>>>('/books', { params: cleanParams(f) })),
  getBook: (id: number) => unwrap(api.get<ApiResponse<Book>>(`/books/${id}`)),
  createBook: (p: BookPayload) => unwrap(api.post<ApiResponse<Book>>('/books', p)),
  updateBook: (id: number, p: BookPayload) => unwrap(api.put<ApiResponse<Book>>(`/books/${id}`, p)),
  removeBook: (id: number) => api.delete(`/books/${id}`),

  categories: () => unwrap(api.get<ApiResponse<BookCategory[]>>('/book-categories')),
  createCategory: (name: string, description?: string) =>
    unwrap(api.post<ApiResponse<BookCategory>>('/book-categories', { name, description })),
  removeCategory: (id: number) => api.delete(`/book-categories/${id}`),

  issue: (bookId: number, studentId: number, loanDays?: number) =>
    unwrap(api.post<ApiResponse<BookIssue>>('/library/issue', { bookId, studentId, loanDays })),
  returnBook: (issueId: number) => unwrap(api.post<ApiResponse<BookIssue>>('/library/return', { issueId })),
  history: (studentId: number, params: PageParams) =>
    unwrap(api.get<ApiResponse<PageResponse<BookIssue>>>(`/library/student/${studentId}/history`, { params })),
  activeIssues: (overdueOnly: boolean, params: PageParams) =>
    unwrap(api.get<ApiResponse<PageResponse<BookIssue>>>('/library/issues', { params: { ...params, overdueOnly } })),
};
