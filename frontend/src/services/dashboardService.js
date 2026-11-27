import apiClient, { unwrap } from './apiClient.js';

export const dashboardService = {
  stats: () => apiClient.get('/dashboard/stats').then(unwrap),
  recentAppointments: () => apiClient.get('/dashboard/appointments').then(unwrap),
};
