import { api } from './client'
import type { ActivityDefinition, ActivityDefinitionRequest } from '../types/activity'

export const activitiesApi = {
  list: () => api.get<ActivityDefinition[]>('/activities/crud'),
  get: (id: number) => api.get<ActivityDefinition>(`/activities/crud/${id}`),
  create: (body: ActivityDefinitionRequest) =>
    api.post<ActivityDefinition>('/activities/crud', body),
  update: (id: number, body: ActivityDefinitionRequest) =>
    api.put<ActivityDefinition>(`/activities/crud/${id}`, body),
  delete: (id: number) => api.delete(`/activities/crud/${id}`),
}
