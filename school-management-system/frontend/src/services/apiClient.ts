import axios, { type AxiosError, type AxiosResponse, type InternalAxiosRequestConfig } from 'axios';
import type { ApiResponse } from '../types/api';
import type { AuthResponse } from '../types/models';
import { tokenStore } from './tokenStore';

export const API_BASE_URL: string = import.meta.env.VITE_API_BASE_URL ?? '/api/v1';

/** One configured Axios instance used by every service file. */
export const api = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true, // send the HttpOnly refresh cookie to /auth/*
  timeout: 15000,
});

// 1) Attach "Authorization: Bearer <token>" to every request
api.interceptors.request.use((config) => {
  const token = tokenStore.get();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// 2) Refresh handling. Several requests may fail with 401 at the same time
//    when the token expires - they all wait for ONE refresh call.
let refreshPromise: Promise<AuthResponse> | null = null;
let sessionExpiredHandler: () => void = () => {};

export function onSessionExpired(handler: () => void) {
  sessionExpiredHandler = handler;
}

export function refreshSession(): Promise<AuthResponse> {
  if (!refreshPromise) {
    refreshPromise = axios
      .post<ApiResponse<AuthResponse>>(`${API_BASE_URL}/auth/refresh`, null, { withCredentials: true })
      .then((res) => {
        tokenStore.set(res.data.data.accessToken);
        return res.data.data;
      })
      .finally(() => {
        refreshPromise = null;
      });
  }
  return refreshPromise;
}

type RetriableConfig = InternalAxiosRequestConfig & { _retry?: boolean };

api.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const original = error.config as RetriableConfig | undefined;
    const isAuthEndpoint = original?.url?.startsWith('/auth/');
    if (error.response?.status === 401 && original && !original._retry && !isAuthEndpoint) {
      original._retry = true;
      try {
        const auth = await refreshSession();
        original.headers.Authorization = `Bearer ${auth.accessToken}`;
        return api(original); // replay the original request with the new token
      } catch {
        tokenStore.clear();
        sessionExpiredHandler();
      }
    }
    return Promise.reject(error);
  },
);

/** Unwraps our { success, message, data } envelope. */
export async function unwrap<T>(request: Promise<AxiosResponse<ApiResponse<T>>>): Promise<T> {
  const response = await request;
  return response.data.data;
}

/** Removes empty values so they are not sent as ?name=&classId= */
export function cleanParams(params: object): Record<string, unknown> {
  return Object.fromEntries(
    Object.entries(params).filter(([, v]) => v !== undefined && v !== null && v !== ''),
  );
}
