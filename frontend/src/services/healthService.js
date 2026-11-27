import apiClient from './apiClient.js';

/**
 * Calls GET /api/health.
 * The backend answers 503 (with a normal body) when the database is down,
 * so 503 is treated as a valid answer rather than an error.
 */
export async function fetchHealth() {
  const response = await apiClient.get('/health', {
    validateStatus: (status) => status === 200 || status === 503,
  });
  return response.data; // { success, message, data: { application, apiStatus, databaseStatus, ... } }
}
