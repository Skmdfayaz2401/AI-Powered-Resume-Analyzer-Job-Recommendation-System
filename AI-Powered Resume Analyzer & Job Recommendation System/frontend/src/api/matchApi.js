import { apiRequest } from './httpClient';

export const matchApi = {
  listForResume(resumeId) {
    return apiRequest(`/matches/resume/${resumeId}`);
  },

  computeForResume(resumeId) {
    return apiRequest(`/matches/resume/${resumeId}/compute`, {
      method: 'POST'
    });
  },

  matchSingleJob(resumeId, jobId) {
    return apiRequest(`/matches/resume/${resumeId}/job/${jobId}`, {
      method: 'POST'
    });
  }
};
