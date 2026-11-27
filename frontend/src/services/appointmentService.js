import apiClient, { cleanParams, unwrap } from './apiClient.js';

export const appointmentService = {
  /** filters: { search, date, from, to, status, doctorId, patientId, recordPending } */
  list: (filters = {}) => apiClient.get('/appointments', { params: cleanParams(filters) }).then(unwrap),
  get: (id) => apiClient.get(`/appointments/${id}`).then(unwrap),
  book: (payload) => apiClient.post('/appointments', payload).then(unwrap),
  reschedule: (id, payload) => apiClient.put(`/appointments/${id}`, payload).then(unwrap),
  updateStatus: (id, status) => apiClient.patch(`/appointments/${id}/status`, { status }).then(unwrap),
  remove: (id) => apiClient.delete(`/appointments/${id}`).then(unwrap),
};
