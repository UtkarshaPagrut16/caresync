import { createContext, useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { authService } from '../services/authService.js';
import { setUnauthorizedHandler, TOKEN_KEY, USER_KEY } from '../services/apiClient.js';

export const AuthContext = createContext(null);

function readStoredUser() {
  try {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

/**
 * Holds the logged-in user for the whole app.
 * The JWT is kept in localStorage so a page refresh keeps the user logged in;
 * on start-up the token is re-checked with GET /api/auth/me.
 */
export function AuthProvider({ children }) {
  const navigate = useNavigate();
  const [user, setUser] = useState(readStoredUser);
  const [initializing, setInitializing] = useState(Boolean(localStorage.getItem(TOKEN_KEY)));

  const clearSession = useCallback(() => {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    setUser(null);
  }, []);

  const logout = useCallback(() => {
    clearSession();
    navigate('/login', { replace: true });
  }, [clearSession, navigate]);

  // Token rejected by the backend (expired, account disabled): log out and explain why.
  useEffect(() => {
    setUnauthorizedHandler((message) => {
      clearSession();
      navigate('/login', { replace: true, state: { message: message || 'Your session has ended. Please log in again.' } });
    });
    return () => setUnauthorizedHandler(null);
  }, [clearSession, navigate]);

  // Re-validate a stored token once when the app starts.
  useEffect(() => {
    if (!localStorage.getItem(TOKEN_KEY)) return;
    authService
      .me()
      .then((freshUser) => {
        localStorage.setItem(USER_KEY, JSON.stringify(freshUser));
        setUser(freshUser);
      })
      .catch((error) => {
        // Only a real rejection (401/403/404) ends the session; a network error keeps it.
        if (error?.response) clearSession();
      })
      .finally(() => setInitializing(false));
  }, [clearSession]);

  const login = useCallback(async (email, password) => {
    const result = await authService.login(email.trim(), password);
    localStorage.setItem(TOKEN_KEY, result.token);
    localStorage.setItem(USER_KEY, JSON.stringify(result.user));
    setUser(result.user);
    return result.user;
  }, []);

  /** Used after the profile page changes the name. */
  const updateUser = useCallback((updated) => {
    localStorage.setItem(USER_KEY, JSON.stringify(updated));
    setUser(updated);
  }, []);

  const hasRole = useCallback((...roles) => Boolean(user && roles.includes(user.role)), [user]);

  const value = useMemo(
    () => ({ user, initializing, isAuthenticated: Boolean(user), login, logout, updateUser, hasRole }),
    [user, initializing, login, logout, updateUser, hasRole]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
