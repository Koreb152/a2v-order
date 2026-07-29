import request from './request'

export const getCpaVersions = () =>
  request.get('/cpa-versions')

export const getCpaVersion = (id) =>
  request.get(`/cpa-versions/${id}`)

export const createCpaVersion = (data) =>
  request.post('/cpa-versions', data)

export const updateCpaVersion = (id, data) =>
  request.put(`/cpa-versions/${id}`, data)

export const deleteCpaVersion = (id) =>
  request.delete(`/cpa-versions/${id}`)

export const recalculateCpaVersion = (id) =>
  request.post(`/cpa-versions/${id}/recalculate`)
