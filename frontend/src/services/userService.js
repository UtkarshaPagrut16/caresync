import apiClient, { unwrap } from './apiClient.js';

export const userService = {
  list: () => apiClient.get('/users').then(unwrap),
  create: (payload) => apiClient.post('/users', payload).then(unwrap),
  update: (id, payload) => apiClient.put(`/users/${id}`, payload).then(unwrap),
  remove: (id) => apiClient.delete(`/users/${id}`).then(unwrap),
  updateProfile: (payload) => apiClient.put('/users/me', payload).then(unwrap),
  changePassword: (payload) => apiClient.put('/users/me/password', payload).then(unwrap),
};
