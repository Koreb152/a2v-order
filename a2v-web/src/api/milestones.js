import request from './request'

export const getMilestones = () =>
  request.get('/milestones')

export const updateMilestone = (id, offsetDays) =>
  request.put(`/milestones/${id}`, { offsetDays })

export const recalculate = () =>
  request.post('/milestones/recalculate')
