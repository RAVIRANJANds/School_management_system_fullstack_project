import { screen } from '@testing-library/react';
import { StudentListPage } from './StudentListPage';
import { fakeAuth, fakeUser, renderWithProviders } from '../../test/renderWithProviders';
import { studentService } from '../../services/studentService';
import type { Student } from '../../types/models';

// Replace the real HTTP services with controllable fakes
vi.mock('../../services/studentService', () => ({ studentService: { search: vi.fn(), remove: vi.fn() } }));
vi.mock('../../services/classService', () => ({ classService: { list: vi.fn().mockResolvedValue([]) } }));

const asha = {
  id: 1, admissionNumber: 'ADM001', rollNumber: 1, firstName: 'Asha', lastName: 'Verma', fullName: 'Asha Verma',
  className: 'Grade 5', sectionName: 'A', guardianName: 'Mr Verma', guardianPhone: '9876543210', status: 'ACTIVE',
} as Student;

describe('StudentListPage', () => {
  beforeEach(() => {
    vi.mocked(studentService.search).mockResolvedValue({
      content: [asha], page: 0, size: 10, totalElements: 1, totalPages: 1, first: true, last: true,
    });
  });

  it('lists students returned by the API', async () => {
    renderWithProviders(<StudentListPage />, { auth: fakeAuth(fakeUser(['ADMIN'])) });
    expect(await screen.findByText('Asha Verma')).toBeInTheDocument();
    expect(screen.getByText('ADM001')).toBeInTheDocument();
    expect(screen.getByText('Grade 5 - A')).toBeInTheDocument();
  });

  it('shows create/edit/delete buttons only to ADMIN', async () => {
    renderWithProviders(<StudentListPage />, { auth: fakeAuth(fakeUser(['TEACHER'])) });
    await screen.findByText('Asha Verma');
    expect(screen.queryByRole('button', { name: /new student/i })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Delete' })).not.toBeInTheDocument();
  });

  it('shows the error message when the API fails', async () => {
    vi.mocked(studentService.search).mockRejectedValue(new Error('Boom'));
    renderWithProviders(<StudentListPage />, { auth: fakeAuth(fakeUser(['ADMIN'])) });
    expect(await screen.findByText('Boom')).toBeInTheDocument();
  });
});
