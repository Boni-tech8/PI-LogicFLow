
import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '/api',
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
  },
})

api.interceptors.request.use((config) => {
  const token = sessionStorage.getItem('logicflow_token')

  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }

  return config
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      sessionStorage.removeItem('logicflow_token')
      sessionStorage.removeItem('logicflow_usuario')

      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
    }

    return Promise.reject(error)
  },
)

export function mensagemErro(error: unknown): string {
  if (axios.isAxiosError(error)) {
    return error.response?.data?.message
      || 'NÃ£o foi possÃ­vel concluir a operaÃ§Ã£o.'
  }

  return 'Ocorreu um erro inesperado.'
}

export default api

