export type RunStatus = 'SCHEDULED' | 'RUNNING' | 'WAITING_ANSWER' | 'PAUSED' | 'COMPLETED' | 'EXPIRED'

export interface ActivityRun {
  id: number
  activityId: number | null
  activityLabel: string | null
  status: RunStatus | null
  answer: string | null
  respondentUserId: string | null
  respondentEmail: string | null
  triggeredAt: string | null
  expiresAt: string | null
  createdAt: string | null
  updatedAt: string | null
}

export interface ActivityRunRequest {
  activityId: number
  params?: string[]
  /** default true: dispara agora; false: cria como SCHEDULED para iniciar depois */
  startImmediately?: boolean
}
