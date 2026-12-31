import { Navigate, Route, Routes } from 'react-router-dom';
import { ProtectedRoute } from './ProtectedRoute';
import { MainLayout } from '../layouts/MainLayout';
import { useAuth } from '../hooks/useAuth';
import { LoginPage } from '../pages/auth/LoginPage';
import { DashboardPage } from '../pages/dashboard/DashboardPage';
import { NotificationsPage } from '../pages/dashboard/NotificationsPage';
import { AuditLogPage } from '../pages/dashboard/AuditLogPage';
import { StudentListPage } from '../pages/students/StudentListPage';
import { StudentDetailPage } from '../pages/students/StudentDetailPage';
import { TeacherListPage } from '../pages/teachers/TeacherListPage';
import { TeacherDetailPage } from '../pages/teachers/TeacherDetailPage';
import { ClassesPage } from '../pages/classes/ClassesPage';
import { ClassDetailPage } from '../pages/classes/ClassDetailPage';
import { AttendancePage } from '../pages/attendance/AttendancePage';
import { LibraryPage } from '../pages/library/LibraryPage';
import { TransportPage } from '../pages/transport/TransportPage';
import { FeesPage } from '../pages/fees/FeesPage';
import { ReceiptPage } from '../pages/fees/ReceiptPage';
import { UsersPage } from '../pages/users/UsersPage';
import { ProfilePage } from '../pages/profile/ProfilePage';
import { StudentPortalPage } from '../pages/portal/StudentPortalPage';
import { ForbiddenPage, NotFoundPage } from '../pages/errors/ErrorPages';

/** Sends each role to its natural home page after login. */
function HomeRedirect() {
  const { hasAnyRole } = useAuth();
  return <Navigate to={hasAnyRole('STUDENT') && !hasAnyRole('ADMIN') ? '/portal' : '/dashboard'} replace />;
}

export function AppRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />

      <Route element={<ProtectedRoute />}>
        <Route element={<MainLayout />}>
          <Route index element={<HomeRedirect />} />
          <Route path="profile" element={<ProfilePage />} />
          <Route path="notifications" element={<NotificationsPage />} />
          <Route path="forbidden" element={<ForbiddenPage />} />
          <Route path="fees/receipt/:paymentId" element={<ReceiptPage />} />
          <Route path="library" element={<LibraryPage />} />

          <Route element={<ProtectedRoute roles={['ADMIN', 'TEACHER', 'LIBRARIAN', 'TRANSPORT_MANAGER']} />}>
            <Route path="dashboard" element={<DashboardPage />} />
            <Route path="students" element={<StudentListPage />} />
          </Route>
          <Route path="students/:id" element={<StudentDetailPage />} />

          <Route element={<ProtectedRoute roles={['ADMIN', 'TEACHER']} />}>
            <Route path="teachers" element={<TeacherListPage />} />
            <Route path="teachers/:id" element={<TeacherDetailPage />} />
            <Route path="classes" element={<ClassesPage />} />
            <Route path="classes/:id" element={<ClassDetailPage />} />
            <Route path="attendance" element={<AttendancePage />} />
          </Route>

          <Route element={<ProtectedRoute roles={['ADMIN', 'TRANSPORT_MANAGER']} />}>
            <Route path="transport" element={<TransportPage />} />
          </Route>

          <Route element={<ProtectedRoute roles={['ADMIN']} />}>
            <Route path="fees" element={<FeesPage />} />
            <Route path="users" element={<UsersPage />} />
            <Route path="audit-logs" element={<AuditLogPage />} />
          </Route>

          <Route element={<ProtectedRoute roles={['STUDENT']} />}>
            <Route path="portal" element={<StudentPortalPage />} />
          </Route>

          <Route path="*" element={<NotFoundPage />} />
        </Route>
      </Route>
    </Routes>
  );
}
