import { api, unwrap } from './apiClient';
import type { ApiResponse, PageParams, PageResponse } from '../types/api';
import type { Bus, BusAllocation, BusRoute, BusStatus, Driver } from '../types/models';

export interface DriverPayload {
  fullName: string;
  licenseNumber: string;
  phone: string;
  licenseExpiry: string;
  address?: string;
}

export interface RoutePayload {
  routeCode: string;
  name: string;
  startPoint: string;
  endPoint: string;
  stops?: string;
  monthlyFee: number;
}

export interface BusPayload {
  registrationNumber: string;
  model?: string;
  capacity: number;
  driverId?: number;
  routeId?: number;
  status?: BusStatus;
}

export const transportService = {
  drivers: () => unwrap(api.get<ApiResponse<Driver[]>>('/drivers')),
  createDriver: (p: DriverPayload) => unwrap(api.post<ApiResponse<Driver>>('/drivers', p)),
  updateDriver: (id: number, p: DriverPayload) => unwrap(api.put<ApiResponse<Driver>>(`/drivers/${id}`, p)),
  removeDriver: (id: number) => api.delete(`/drivers/${id}`),

  routes: () => unwrap(api.get<ApiResponse<BusRoute[]>>('/routes')),
  createRoute: (p: RoutePayload) => unwrap(api.post<ApiResponse<BusRoute>>('/routes', p)),
  updateRoute: (id: number, p: RoutePayload) => unwrap(api.put<ApiResponse<BusRoute>>(`/routes/${id}`, p)),
  updateFee: (id: number, monthlyFee: number) =>
    unwrap(api.patch<ApiResponse<BusRoute>>(`/routes/${id}/fee`, { monthlyFee })),
  removeRoute: (id: number) => api.delete(`/routes/${id}`),

  buses: (params: PageParams) => unwrap(api.get<ApiResponse<PageResponse<Bus>>>('/buses', { params })),
  createBus: (p: BusPayload) => unwrap(api.post<ApiResponse<Bus>>('/buses', p)),
  updateBus: (id: number, p: BusPayload) => unwrap(api.put<ApiResponse<Bus>>(`/buses/${id}`, p)),
  removeBus: (id: number) => api.delete(`/buses/${id}`),
  busStudents: (id: number) => unwrap(api.get<ApiResponse<BusAllocation[]>>(`/buses/${id}/students`)),

  allocate: (p: { studentId: number; busId: number; pickupStop?: string; startDate?: string }) =>
    unwrap(api.post<ApiResponse<BusAllocation>>('/bus-allocations', p)),
  endAllocation: (id: number) => unwrap(api.post<ApiResponse<BusAllocation>>(`/bus-allocations/${id}/end`)),
  studentAllocations: (studentId: number) =>
    unwrap(api.get<ApiResponse<BusAllocation[]>>(`/bus-allocations/student/${studentId}`)),
};
