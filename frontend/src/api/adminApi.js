import { apiRequest } from './httpClient';

export const adminApi = {
  getOverview() {
    return apiRequest('/admin/overview');
  },

  updateUser(userId, payload) {
    return apiRequest(`/admin/users/${userId}`, {
      method: 'PUT',
      body: JSON.stringify(payload)
    });
  }
};
