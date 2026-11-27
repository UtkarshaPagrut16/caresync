import apiClient, { cleanParams, unwrap } from './apiClient.js';

export const medicalRecordService = {
  list: (search) => apiClient.get('/medical-records', { params: cleanParams({ search }) }).then(unwrap),
  byPatient: (patientId) => apiClient.get(`/medical-records/patient/${patientId}`).then(unwrap),
  get: (id) => apiClient.get(`/medical-records/${id}`).then(unwrap),
  create: (payload) => apiClient.post('/medical-records', payload).then(unwrap),
  update: (id, payload) => apiClient.put(`/medical-records/${id}`, payload).then(unwrap),
};
