import { screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { AxiosError, AxiosHeaders } from 'axios';
import { LoginPage } from './LoginPage';
import { fakeAuth, fakeUser, renderWithProviders } from '../../test/renderWithProviders';

describe('LoginPage', () => {
  it('shows validation errors when fields are empty', async () => {
    const auth = fakeAuth(null);
    renderWithProviders(<LoginPage />, { route: '/signin', path: '/signin', auth });

    await userEvent.click(screen.getByRole('button', { name: /sign in/i }));

    expect(await screen.findByText('Username is required')).toBeInTheDocument();
    expect(screen.getByText('Password is required')).toBeInTheDocument();
    expect(auth.login).not.toHaveBeenCalled();
  });

  it('logs in and navigates home', async () => {
    const login = vi.fn().mockResolvedValue(fakeUser(['ADMIN']));
    renderWithProviders(<LoginPage />, { route: '/signin', path: '/signin', auth: fakeAuth(null, { login }) });

    await userEvent.type(screen.getByLabelText('Username'), 'admin');
    await userEvent.type(screen.getByLabelText('Password'), 'secret123');
    await userEvent.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => expect(login).toHaveBeenCalledWith('admin', 'secret123'));
    expect(await screen.findByText('home page')).toBeInTheDocument();
  });

  it('shows the server message on wrong credentials', async () => {
    const headers = new AxiosHeaders();
    const error = new AxiosError('401', 'ERR', { headers }, null,
      { status: 401, data: { message: 'Invalid username or password' }, statusText: '', headers, config: { headers } });
    const login = vi.fn().mockRejectedValue(error);
    renderWithProviders(<LoginPage />, { route: '/signin', path: '/signin', auth: fakeAuth(null, { login }) });

    await userEvent.type(screen.getByLabelText('Username'), 'admin');
    await userEvent.type(screen.getByLabelText('Password'), 'wrong');
    await userEvent.click(screen.getByRole('button', { name: /sign in/i }));

    expect(await screen.findByText('Invalid username or password')).toBeInTheDocument();
  });
});
