import { createContext, useCallback, useEffect, useMemo, useState, type ReactNode } from 'react';
import { onSessionExpired, refreshSession } from '../services/apiClient';
import { authService } from '../services/authService';
import { tokenStore } from '../services/tokenStore';
import type { Role } from '../types/api';
import type { UserInfo } from '../types/models';

export interface AuthContextValue {
  user: UserInfo | null;
  /** true while we try to restore the session on page load */
  initializing: boolean;
  login: (username: string, password: string) => Promise<UserInfo>;
  logout: () => Promise<void>;
  hasAnyRole: (...roles: Role[]) => boolean;
}

export const AuthContext = createContext<AuthContextValue | null>(null);

/**
 * Holds "who is logged in" for the whole app (React Context = global state
 * without prop drilling). On startup it calls /auth/refresh: if the HttpOnly
 * refresh cookie is still valid, the user stays logged in after a reload.
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserInfo | null>(null);
  const [initializing, setInitializing] = useState(true);

  useEffect(() => {
    let cancelled = false;
    refreshSession()
      .then((auth) => !cancelled && setUser(auth.user))
      .catch(() => !cancelled && setUser(null))
      .finally(() => !cancelled && setInitializing(false));
    // when a refresh fails mid-session, drop the user -> routes redirect to /login
    onSessionExpired(() => setUser(null));
    return () => {
      cancelled = true;
    };
  }, []);

  const login = useCallback(async (username: string, password: string) => {
    const auth = await authService.login(username, password);
    tokenStore.set(auth.accessToken);
    setUser(auth.user);
    return auth.user;
  }, []);

  const logout = useCallback(async () => {
    try {
      await authService.logout();
    } finally {
      tokenStore.clear();
      setUser(null);
    }
  }, []);

  const hasAnyRole = useCallback(
    (...roles: Role[]) => !!user && user.roles.some((r) => roles.includes(r)),
    [user],
  );

  const value = useMemo(
    () => ({ user, initializing, login, logout, hasAnyRole }),
    [user, initializing, login, logout, hasAnyRole],
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
