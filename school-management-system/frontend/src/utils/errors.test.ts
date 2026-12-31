import { AxiosError, AxiosHeaders } from 'axios';
import { getErrorMessage, getFieldErrors } from './errors';

function axiosError(status: number, data: unknown) {
  const headers = new AxiosHeaders();
  return new AxiosError('fail', 'ERR', { headers }, null, { status, data, statusText: '', headers, config: { headers } });
}

describe('error helpers', () => {
  it('reads the backend message', () => {
    expect(getErrorMessage(axiosError(409, { message: 'Admission number already exists' }))).toBe('Admission number already exists');
  });

  it('explains a network failure', () => {
    expect(getErrorMessage(new AxiosError('Network Error'))).toMatch(/Cannot reach the server/);
  });

  it('extracts field errors from a 400', () => {
    expect(getFieldErrors(axiosError(400, { message: 'Validation failed', fieldErrors: { email: 'Invalid email' } })))
      .toEqual({ email: 'Invalid email' });
  });
});
