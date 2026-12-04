import axios from 'axios'
import router from '@/router'

const request = axios.create({
  baseURL: '/api',
  // 默认放宽：文章保存、百炼生图等可能较慢；单项请求仍可在调用处覆盖
  timeout: 120000
})

request.interceptors.request.use(config => {
  if (!['get', 'head'].includes(config.method)) {
    config.headers['X-Ayeez-Admin-Request'] = '1'
  }
  return config
})

// 响应拦截器 - 统一处理 401 和数据格式
request.interceptors.response.use(
  response => {
    const { code, message, data } = response.data
    if (code === 200) {
      return data
    } else {
      console.error('接口错误:', message)
      return Promise.reject(new Error(message))
    }
  },
  error => {
    if (error.response?.status === 429) {
      return Promise.reject(new Error(error.response.data?.message || '登录尝试过多，请稍后重试'))
    }
    if (error.response?.status === 401 && !error.config?.skipAuthRedirect) {
      router.push('/login')
    }
    return Promise.reject(error)
  }
)

export default request
