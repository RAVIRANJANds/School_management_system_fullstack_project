import type { ReactElement } from 'react';
import { render } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { AuthContext, type AuthContextValue } from '../context/AuthContext';
import type { Role } from '../types/api';
import type { UserInfo } from '../types/models';

export function fakeUser(roles: Role[], overrides: Partial<UserInfo> = {}): UserInfo {
  return { id: 1, username: 'tester', email: 't@school.test', roles, studentId: null, teacherId: null, displayName: 'Test User', ...overrides };
}

export function fakeAuth(user: UserInfo | null, overrides: Partial<AuthContextValue> = {}): AuthContextValue {
  return {
    user,
    initializing: false,
    login: vi.fn(),
    logout: vi.fn(),
    hasAnyRole: (...roles) => !!user && user.roles.some((r) => roles.includes(r)),
    ...overrides,
  };
}

/** Renders a page inside a router + a fake (controllable) auth context. */
export function renderWithProviders(ui: ReactElement, { auth = fakeAuth(null), route = '/under-test', path = '/under-test' } = {}) {
  return render(
    <AuthContext.Provider value={auth}>
      <MemoryRouter initialEntries={[route]}>
        <Routes>
          <Route path={path} element={ui} />
          <Route path="/login" element={<div>login page</div>} />
          <Route path="/forbidden" element={<div>forbidden page</div>} />
          <Route path="/" element={<div>home page</div>} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  );
}
