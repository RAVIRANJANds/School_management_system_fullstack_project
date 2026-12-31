/**
 * The access token lives ONLY in memory (a module variable).
 * It is never written to localStorage/sessionStorage, where any injected
 * script (XSS) could read it. A page reload loses it - that's fine: the app
 * calls /auth/refresh on startup, and the browser sends the HttpOnly refresh
 * cookie automatically to get a new one.
 */
let accessToken: string | null = null;

export const tokenStore = {
  get: () => accessToken,
  set: (token: string) => {
    accessToken = token;
  },
  clear: () => {
    accessToken = null;
  },
};
