import apiClient, { unwrap } from './apiClient.js';

export const authService = {
  login: (email, password) => apiClient.post('/auth/login', { email, password }).then(unwrap),
  register: (payload) => apiClient.post('/auth/register', payload).then(unwrap),
  me: () => apiClient.get('/auth/me').then(unwrap),
};
