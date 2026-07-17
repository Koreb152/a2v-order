import request from './request'

export const getChecklist = (orderId) =>
  request.get(`/orders/${orderId}/checklist`)

export const updateChecklistItem = (orderId, itemNo, data) =>
  request.put(`/orders/${orderId}/checklist/${itemNo}`, data)
