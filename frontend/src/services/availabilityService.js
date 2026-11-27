import apiClient, { cleanParams, unwrap } from './apiClient.js';

export const availabilityService = {
  listByDoctor: (doctorId) => apiClient.get(`/availability/doctor/${doctorId}`).then(unwrap),
  slots: (doctorId, date, excludeAppointmentId) =>
    apiClient
      .get(`/availability/doctor/${doctorId}/slots`, { params: cleanParams({ date, excludeAppointmentId }) })
      .then(unwrap),
  create: (payload) => apiClient.post('/availability', payload).then(unwrap),
  update: (id, payload) => apiClient.put(`/availability/${id}`, payload).then(unwrap),
  remove: (id) => apiClient.delete(`/availability/${id}`).then(unwrap),
};
