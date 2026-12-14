import axios from 'axios'

const api = axios.create({ baseURL: import.meta.env.VITE_API_BASE || '/api', timeout: 10000 })
api.interceptors.request.use(config => {
  const user = JSON.parse(localStorage.getItem('campus-user') || 'null')
  if (user?.token) config.headers.Authorization = `Bearer ${user.token}`
  return config
})
api.interceptors.response.use(r => r, error => {
  const status = error.response?.status
  const path = `${error.config?.baseURL || '/api'}${error.config?.url || ''}`
  const message = error.response?.data?.message
    || (status ? `请求失败（HTTP ${status}，${path}）`
      : error.code === 'ECONNABORTED' ? `请求超时（${path}）`
        : `无法连接接口（${error.code || error.message || '未知错误'}，${path}）`)
  return Promise.reject(new Error(message))
})
export default api

