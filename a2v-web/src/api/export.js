import request from './request'

export const importExcel = (file) => {
  const form = new FormData()
  form.append('file', file)
  return request.post('/export/import', form, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export const downloadAllOrders = () => {
  return request.get('/export/excel', { responseType: 'blob' })
}

export const downloadOrderDetail = (orderId) => {
  return request.get(`/export/order/${orderId}`, { responseType: 'blob' })
}
