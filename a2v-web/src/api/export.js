import request from './request'

export const importExcel = (file) => {
  const form = new FormData()
  form.append('file', file)
  return request.post('/export/import', form, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
