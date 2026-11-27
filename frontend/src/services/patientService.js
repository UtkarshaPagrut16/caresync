import apiClient, { cleanParams, unwrap } from './apiClient.js';

export const patientService = {
  list: (search) => apiClient.get('/patients', { params: cleanParams({ search }) }).then(unwrap),
  get: (id) => apiClient.get(`/patients/${id}`).then(unwrap),
  create: (payload) => apiClient.post('/patients', payload).then(unwrap),
  update: (id, payload) => apiClient.put(`/patients/${id}`, payload).then(unwrap),
  remove: (id) => apiClient.delete(`/patients/${id}`).then(unwrap),
};
