import axios from 'axios'

const api = axios.create({ baseURL: import.meta.env.VITE_API_BASE || '/api', timeout: 10000 })
api.interceptors.request.use(config => {
  const user = JSON.parse(localStorage.getItem('campus-user') || 'null')
  if (user?.userId) config.headers['X-User-Id'] = user.userId
  return config
})
api.interceptors.response.use(r => r, error => {
  const message = error.response?.data?.message || (error.code === 'ECONNABORTED' ? '请求超时，请稍后重试' : '网络连接失败')
  return Promise.reject(new Error(message))
})
export default api

