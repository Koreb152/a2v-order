import request from './request'

export const getUsers = (page, pageSize) =>
  request.post('/user/list', null, { params: { page, pageSize } })

export const createUser = (data) =>
  request.post('/user/add', data)

export const updateUser = (id, data) =>
  request.post(`/user/update/${id}`, data)

export const deleteUser = (id) =>
  request.delete(`/user/delete/${id}`)
