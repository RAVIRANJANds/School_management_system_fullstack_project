import { api, cleanParams, unwrap } from './apiClient';
import type { ApiResponse, PageParams, PageResponse } from '../types/api';
import type { Fee, FeePayment, FeeStructure, FeeType, PaymentMethod, PaymentStatus, Receipt } from '../types/models';

export interface StructurePayload {
  classId: number;
  feeType: FeeType;
  amount: number;
  academicYear: string;
  description?: string;
}

export const feeService = {
  structures: (classId?: number) =>
    unwrap(api.get<ApiResponse<FeeStructure[]>>('/fee-structures', { params: cleanParams({ classId }) })),
  createStructure: (p: StructurePayload) => unwrap(api.post<ApiResponse<FeeStructure>>('/fee-structures', p)),
  removeStructure: (id: number) => api.delete(`/fee-structures/${id}`),
  generate: (feeStructureId: number, dueDate: string) =>
    unwrap(api.post<ApiResponse<{ feeStructureId: number; created: number; skippedAlreadyExisting: number }>>(
      '/fees/generate', { feeStructureId, dueDate })),
  createFee: (p: { studentId: number; description: string; amount: number; dueDate: string }) =>
    unwrap(api.post<ApiResponse<Fee>>('/fees', p)),
  search: (filters: PageParams & { status?: PaymentStatus; studentId?: number }) =>
    unwrap(api.get<ApiResponse<PageResponse<Fee>>>('/fees', { params: cleanParams(filters) })),
  studentFees: (studentId: number) => unwrap(api.get<ApiResponse<Fee[]>>(`/fees/student/${studentId}`)),
  pay: (p: { feeId: number; amount: number; method: PaymentMethod; remarks?: string }) =>
    unwrap(api.post<ApiResponse<FeePayment>>('/fees/payments', p)),
  paymentHistory: (studentId: number, params: PageParams) =>
    unwrap(api.get<ApiResponse<PageResponse<FeePayment>>>(`/fees/payments/${studentId}`, { params })),
  receipt: (paymentId: number) => unwrap(api.get<ApiResponse<Receipt>>(`/fees/payments/receipt/${paymentId}`)),
};
