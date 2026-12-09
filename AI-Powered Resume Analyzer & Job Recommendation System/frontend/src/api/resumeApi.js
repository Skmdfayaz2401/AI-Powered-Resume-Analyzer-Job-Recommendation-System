import { apiRequest, fetchBlobWithAuth } from './httpClient';

export const resumeApi = {
  list() {
    return apiRequest('/resumes');
  },

  getById(id) {
    return apiRequest(`/resumes/${id}`);
  },

  upload({ file, title, analyze = true }) {
    const formData = new FormData();
    formData.append('file', file);
    if (title && title.trim()) {
      formData.append('title', title.trim());
    }
    formData.append('analyze', String(analyze));

    return apiRequest('/resumes/upload', {
      method: 'POST',
      body: formData
    });
  },

  analyze(id) {
    return apiRequest(`/resumes/${id}/analyze`, {
      method: 'POST'
    });
  },

  remove(id) {
    return apiRequest(`/resumes/${id}`, {
      method: 'DELETE'
    });
  },

  downloadPdfBlob(id) {
    return fetchBlobWithAuth(`/resumes/${id}/file`);
  }
};
