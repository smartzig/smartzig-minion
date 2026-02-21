import { api } from './client'
import type { ActivityRun, ActivityRunRequest } from '../types/run'

function searchParams(page: number, size: number, activityId?: number, status?: string): string {
  const params = new URLSearchParams()
  params.set('page', String(page))
  params.set('size', String(size))
  if (activityId != null) params.set('activityId', String(activityId))
  if (status) params.set('status', status)
  return params.toString()
}

export const runsApi = {
  list: (page = 0, size = 20, activityId?: number, status?: string) =>
    api.get<ActivityRun[]>(`/runs?${searchParams(page, size, activityId, status)}`),
  get: (id: number) => api.get<ActivityRun>(`/runs/${id}`),
  create: (body: ActivityRunRequest) => api.post<ActivityRun>('/runs', body),
  start: (id: number) => api.post<ActivityRun>(`/runs/${id}/start`, {}),
  pause: (id: number) => api.post<ActivityRun>(`/runs/${id}/pause`, {}),
  resume: (id: number) => api.post<ActivityRun>(`/runs/${id}/resume`, {}),
  delete: (id: number) => api.delete(`/runs/${id}`),
}
