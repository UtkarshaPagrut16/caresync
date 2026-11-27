import axios from 'axios';

export const TOKEN_KEY = 'caresync.token';
export const USER_KEY = 'caresync.user';

/**
 * One shared Axios instance for the whole app.
 * - adds "Authorization: Bearer <token>" to every request after login;
 * - when the backend answers 401 (token missing/expired), notifies AuthContext,
 *   which logs the user out and shows the login page.
 */
const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json' },
});

let unauthorizedHandler = null;

/** AuthContext registers what to do on 401. */
export function setUnauthorizedHandler(handler) {
  unauthorizedHandler = handler;
}

apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status;
    const url = error?.config?.url || '';
    const isAuthCall = url.includes('/auth/login') || url.includes('/auth/register');
    if (status === 401 && !isAuthCall && unauthorizedHandler) {
      unauthorizedHandler(error.response.data?.message);
    }
    return Promise.reject(error);
  }
);

/** Removes empty values so they are not sent as query parameters. */
export function cleanParams(params = {}) {
  return Object.fromEntries(
    Object.entries(params).filter(([, value]) => value !== undefined && value !== null && value !== '')
  );
}

/** Every backend response is { success, message, data }; most callers only need data. */
export const unwrap = (response) => response.data.data;

export default apiClient;
