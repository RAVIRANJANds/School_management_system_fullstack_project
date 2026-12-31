import { screen } from '@testing-library/react';
import { Route, Routes } from 'react-router-dom';
import { ProtectedRoute } from './ProtectedRoute';
import { fakeAuth, fakeUser, renderWithProviders } from '../test/renderWithProviders';

function Guarded({ roles }: { roles?: Parameters<typeof ProtectedRoute>[0]['roles'] }) {
  return (
    <Routes>
      <Route element={<ProtectedRoute roles={roles} />}>
        <Route path="*" element={<div>secret page</div>} />
      </Route>
    </Routes>
  );
}

describe('ProtectedRoute', () => {
  it('redirects anonymous users to /login', () => {
    renderWithProviders(<Guarded />, { route: '/fees', path: '/fees' });
    expect(screen.getByText('login page')).toBeInTheDocument();
  });

  it('sends a logged-in user without the role to /forbidden', () => {
    renderWithProviders(<Guarded roles={['ADMIN']} />, { route: '/fees', path: '/fees', auth: fakeAuth(fakeUser(['STUDENT'])) });
    expect(screen.getByText('forbidden page')).toBeInTheDocument();
  });

  it('shows the page for an allowed role', () => {
    renderWithProviders(<Guarded roles={['ADMIN']} />, { route: '/fees', path: '/fees', auth: fakeAuth(fakeUser(['ADMIN'])) });
    expect(screen.getByText('secret page')).toBeInTheDocument();
  });

  it('shows a spinner while the session is being restored', () => {
    renderWithProviders(<Guarded />, { route: '/fees', path: '/fees', auth: fakeAuth(null, { initializing: true }) });
    expect(screen.getByRole('status')).toBeInTheDocument();
  });
});
