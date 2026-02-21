import { api } from './client'
import type { ActivityType } from '../types/activity'

/** Tipos de atividade são definidos somente em código; API apenas leitura. */
export const activityTypesApi = {
  list: () => api.get<ActivityType[]>('/activity-types'),
  get: (id: number) => api.get<ActivityType>(`/activity-types/${id}`),
}
