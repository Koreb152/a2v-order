import request from './request'

export const login = (username, password) =>
  request.post('/auth/login', { username, password })

export const refreshToken = () =>
  request.post('/auth/refresh')

export const getCurrentUser = () =>
  request.get('/auth/me')
