import axios from 'axios'
const base = import.meta.env.VITE_API_BASE_URL || 'http://10.10.204.123:8080'
const api = axios.create({ baseURL: base })

api.interceptors.request.use(cfg => {
  const token = localStorage.getItem('TOKEN')
  if (token) cfg.headers.Authorization = `Bearer ${token}`
  return cfg
})

export default {
  auth: {
    register: (username, password) => api.post('/api/auth/register', { username, password }),
    login: (username, password) => api.post('/api/auth/login', { username, password })
  },
  pdf: {
    upload: (formData) => api.post('/api/pdf/upload', formData, { timeout: 600000 }), // 10 min timeout
    list: () => api.get('/api/pdf/list'),
    listPublic: () => api.get('/api/pdf/list/public'),
    get: (id) => api.get(`/api/pdf/${id}`),
    generateMarkdown: (id) => api.post(`/api/pdf/${id}/generate-markdown`),
    delete: (id) => api.delete(`/api/pdf/${id}`)
  },
  tasks: {
    list: (uid) => api.get('/api/tasks/list', { params: { uid } })
  },
  chat: {
    createSession: (pdfId, title) => api.post('/api/chat/session', { pdfId, title }),
    listMessages: (chatId) => api.get(`/api/chat/${chatId}/messages`),
    sendMessage: (chatId, message) => api.post(`/api/chat/${chatId}/message`, { message })
  },
  report: {
    generate: (chatId) => api.post(`/api/report/generate/${chatId}`),
    get: (chatId) => api.get(`/api/report/${chatId}`),
    edit: (chatId, prompt) => api.post(`/api/report/edit/${chatId}`, { prompt }),
    download: (chatId) => api.get(`/api/report/download/${chatId}`, { responseType: 'blob' })
  },
  // 在 export 默认对象中添加：
  admin: {
    auth: (password) => api.post('/api/admin/auth', { password }),
    listUsers: (password) => api.get('/api/admin/users', { headers: { 'X-Admin-Password': password } }),
    deleteUser: (uid, password) => api.delete(`/api/admin/users/${uid}`, { headers: { 'X-Admin-Password': password } }),
    listUsersWithTasks: (password) => api.get('/api/admin/users-with-tasks', { headers: { 'X-Admin-Password': password } }),
    deleteUserTasks: (uid, password) => api.delete(`/api/admin/users/${uid}/tasks`, { headers: { 'X-Admin-Password': password } })
  }
}
