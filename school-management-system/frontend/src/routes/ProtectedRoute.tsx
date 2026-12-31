import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../hooks/useAuth';
import type { Role } from '../types/api';
import { Loader } from '../components/common/Loader';

/**
 * Guards a group of routes.
 *  - not logged in        -> /login (remembering where the user wanted to go)
 *  - logged in, wrong role -> /forbidden
 * NOTE: this only hides UI. The REAL protection is the backend's @PreAuthorize.
 */
export function ProtectedRoute({ roles }: { roles?: Role[] }) {
  const { user, initializing, hasAnyRole } = useAuth();
  const location = useLocation();

  if (initializing) return <Loader fullPage />;
  if (!user) return <Navigate to="/login" replace state={{ from: location }} />;
  if (roles && !hasAnyRole(...roles)) return <Navigate to="/forbidden" replace />;
  return <Outlet />;
}
