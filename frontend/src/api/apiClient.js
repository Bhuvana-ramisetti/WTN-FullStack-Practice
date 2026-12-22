
import axios from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '';

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 60000,
  headers: {
    'Content-Type': 'application/json',
  },
});

// JWT Authentication
apiClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('sms_token');

    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }

    return config;
  },
  (error) => Promise.reject(error)
);

// Handle unauthorized requests
apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      const isAuthEndpoint = [
        '/api/auth/login',
        '/api/auth/register',
        '/api/auth/forgot-password',
        '/api/auth/reset-password',
      ].some((url) => error.config?.url?.includes(url));

      if (!isAuthEndpoint) {
        localStorage.removeItem('sms_token');
        localStorage.removeItem('sms_user');

        if (window.location.pathname !== '/login') {
          window.location.href = '/login';
        }
      }
    }

    return Promise.reject(error);
  }
);

// Authentication APIs
export const authApi = {
  login: (data) => apiClient.post('/api/auth/login', data),
  register: (data) => apiClient.post('/api/auth/register', data),
  profile: () => apiClient.get('/api/auth/profile'),
  forgotPassword: (data) =>
    apiClient.post('/api/auth/forgot-password', data),
  resetPassword: (data) =>
    apiClient.post('/api/auth/reset-password', data),
};

// Dashboard APIs
export const dashboardApi = {
  getStats: () => apiClient.get('/api/dashboard/stats'),
};

// Student APIs
export const studentApi = {
  getAll: (params) => apiClient.get('/api/students', { params }),

  getByEmail: (email) =>
    apiClient.get('/api/students/by-email', {
      params: { email },
    }),

  getById: (id) => apiClient.get(`/api/students/${id}`),

  getFullDetails: (id) =>
    apiClient.get(`/api/students/${id}/details`),

  create: (data) => apiClient.post('/api/students', data),

  update: (id, data) =>
    apiClient.put(`/api/students/${id}`, data),

  delete: (id) => apiClient.delete(`/api/students/${id}`),

  getByDepartment: (dept) =>
    apiClient.get(
      `/api/students/department/${encodeURIComponent(dept)}`
    ),
};

// Department APIs
export const departmentApi = {
  getAll: () => apiClient.get('/api/departments'),

  create: (data) => apiClient.post('/api/departments', data),

  update: (id, data) =>
    apiClient.put(`/api/departments/${id}`, data),

  delete: (id) => apiClient.delete(`/api/departments/${id}`),

  getStudents: (id) =>
    apiClient.get(`/api/departments/${id}/students`),
};

// Faculty APIs
export const facultyApi = {
  getAll: () => apiClient.get('/api/faculty'),
};

// Course and Subject Material APIs
export const courseApi = {
  getAll: (params) =>
    apiClient.get('/api/courses', { params }),

  getFacultyCourses: () =>
    apiClient.get('/api/courses/faculty/me'),

  create: (data) =>
    apiClient.post('/api/courses', data),

  update: (id, data) =>
    apiClient.put(`/api/courses/${id}`, data),

  delete: (id) =>
    apiClient.delete(`/api/courses/${id}`),

  assign: (data) =>
    apiClient.post('/api/courses/assign', data),

  getByStudent: (studentId) =>
    apiClient.get(`/api/courses/student/${studentId}`),

  unassign: (studentId, courseId) =>
    apiClient.delete(
      `/api/courses/assign/${studentId}/${courseId}`
    ),

  getEvents: () =>
    apiClient.get('/api/courses/events'),

  // Get uploaded PDFs for a subject
  getMaterials: (courseId) =>
    apiClient.get(`/api/courses/${courseId}/materials`),

  // Upload PDF by student or faculty
  uploadMaterial: (courseId, formData) =>
    apiClient.post(
      `/api/courses/${courseId}/materials`,
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    ),

  // Download PDF
  downloadMaterial: (materialId) =>
    apiClient.get(
      `/api/courses/materials/${materialId}/download`,
      {
        responseType: 'blob',
      }
    ),
};

// Marks APIs
export const marksApi = {
  getAll: (params) =>
    apiClient.get('/api/marks', { params }),

  create: (data) =>
    apiClient.post('/api/marks', data),

  update: (id, data) =>
    apiClient.put(`/api/marks/${id}`, data),

  delete: (id) =>
    apiClient.delete(`/api/marks/${id}`),

  getStudentSummary: (studentId) =>
    apiClient.get(`/api/marks/student/${studentId}/summary`),

  getOverallSummary: () =>
    apiClient.get('/api/marks/summary/overall'),

  getEvents: () =>
    apiClient.get('/api/marks/events'),
};

export default apiClient;
