import axios from 'axios';
import type { FieldValues, Path, UseFormSetError } from 'react-hook-form';
import type { ApiErrorBody } from '../types/api';

/** Turns any error into a message that can be shown to the user. */
export function getErrorMessage(error: unknown): string {
  if (axios.isAxiosError<ApiErrorBody>(error)) {
    if (!error.response) {
      return 'Cannot reach the server. Is the backend running?';
    }
    return error.response.data?.message ?? `Request failed (${error.response.status})`;
  }
  return error instanceof Error ? error.message : 'Something went wrong';
}

export function getFieldErrors(error: unknown): Record<string, string> {
  if (axios.isAxiosError<ApiErrorBody>(error)) {
    return error.response?.data?.fieldErrors ?? {};
  }
  return {};
}

/** Shows backend validation errors (400 fieldErrors) next to the matching form inputs. */
export function applyServerErrors<T extends FieldValues>(error: unknown, setError: UseFormSetError<T>): boolean {
  const fieldErrors = getFieldErrors(error);
  const entries = Object.entries(fieldErrors);
  entries.forEach(([field, message]) => setError(field as Path<T>, { type: 'server', message }));
  return entries.length > 0;
}
