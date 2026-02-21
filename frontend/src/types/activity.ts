export interface ActivityType {
  id: number
  code: string
  label: string
}

export interface ActivityDefinition {
  id: number
  label: string
  dsType: string
  cronjob: string
  expirationMinutes: number
  channelName: string
  answerTypeId: number
  answerTypeCode: string
  actionIdPrefix: string
  responseYes: string
  responseNo: string
  responsePostpone: string
  ensureChannel: boolean
  adminEmail: string
  createdAt?: string
  updatedAt?: string
}

export interface ActivityDefinitionRequest {
  label: string
  dsType: string
  cronjob: string
  expirationMinutes: number
  channelName: string
  answerTypeId: number
  actionIdPrefix: string
  responseYes: string
  responseNo: string
  responsePostpone: string
  ensureChannel: boolean
  adminEmail: string
}

