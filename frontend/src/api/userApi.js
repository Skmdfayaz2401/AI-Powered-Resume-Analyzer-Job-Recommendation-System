import { apiRequest } from './httpClient';

export const userApi = {
  getProfile() {
    return apiRequest('/users/me');
  },

  updateProfile(payload) {
    return apiRequest('/users/me', {
      method: 'PUT',
      body: JSON.stringify(payload)
    });
  },

  changePassword(payload) {
    return apiRequest('/users/me/password', {
      method: 'PUT',
      body: JSON.stringify(payload)
    });
  }
};
