import apiClient, { cleanParams, unwrap } from './apiClient.js';

export const doctorService = {
  list: (filters = {}) => apiClient.get('/doctors', { params: cleanParams(filters) }).then(unwrap),
  get: (id) => apiClient.get(`/doctors/${id}`).then(unwrap),
  specializations: () => apiClient.get('/doctors/specializations').then(unwrap),
  create: (payload) => apiClient.post('/doctors', payload).then(unwrap),
  update: (id, payload) => apiClient.put(`/doctors/${id}`, payload).then(unwrap),
  setActive: (id, active) => apiClient.patch(`/doctors/${id}/status`, { active }).then(unwrap),
  remove: (id) => apiClient.delete(`/doctors/${id}`).then(unwrap),
};
