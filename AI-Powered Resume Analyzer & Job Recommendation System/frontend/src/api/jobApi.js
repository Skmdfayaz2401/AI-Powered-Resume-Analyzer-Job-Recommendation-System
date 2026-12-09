import { apiRequest } from './httpClient';

export const jobApi = {
  list(params = {}) {
    const search = new URLSearchParams();
    if (params.keyword) search.set('keyword', params.keyword);
    if (params.experienceLevel) search.set('experienceLevel', params.experienceLevel);
    if (params.employmentType) search.set('employmentType', params.employmentType);
    const qs = search.toString();
    return apiRequest(`/jobs${qs ? `?${qs}` : ''}`);
  },

  getById(id) {
    return apiRequest(`/jobs/${id}`);
  },

  create(payload) {
    return apiRequest('/jobs', {
      method: 'POST',
      body: JSON.stringify(payload)
    });
  },

  update(id, payload) {
    return apiRequest(`/jobs/${id}`, {
      method: 'PUT',
      body: JSON.stringify(payload)
    });
  },

  setStatus(id, active) {
    return apiRequest(`/jobs/${id}/status?active=${active}`, {
      method: 'PATCH'
    });
  },

  remove(id) {
    return apiRequest(`/jobs/${id}`, {
      method: 'DELETE'
    });
  }
};
