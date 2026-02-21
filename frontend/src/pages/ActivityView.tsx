import { useParams, useNavigate } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import { Card, Descriptions, Button } from 'antd'
import { activitiesApi } from '../api/activities'

export function ActivityView() {
  const { id } = useParams<{ id: string }>()
  const numericId = id ? parseInt(id, 10) : 0
  const navigate = useNavigate()

  const { data: activity, isLoading } = useQuery({
    queryKey: ['activity', numericId],
    queryFn: () => activitiesApi.get(numericId),
  })

  if (isLoading || !activity) return <Card loading />

  return (
    <Card
      title={activity.label}
      extra={
        <Button type="primary" onClick={() => navigate(`/activities/${id}/edit`)}>
          Editar
        </Button>
      }
    >
      <Descriptions column={1} bordered>
        <Descriptions.Item label="ID">{activity.id}</Descriptions.Item>
        <Descriptions.Item label="Label">{activity.label}</Descriptions.Item>
        <Descriptions.Item label="Tipo (dominio)">{activity.dsType}</Descriptions.Item>
        <Descriptions.Item label="Cronjob">{activity.cronjob || '-'}</Descriptions.Item>
        <Descriptions.Item label="Expiracao (min)">{activity.expirationMinutes}</Descriptions.Item>
        <Descriptions.Item label="Canal">{activity.channelName}</Descriptions.Item>
        <Descriptions.Item label="Tipo resposta">{activity.answerTypeCode}</Descriptions.Item>
        <Descriptions.Item label="Action ID prefix">{activity.actionIdPrefix}</Descriptions.Item>
        <Descriptions.Item label="Resposta Sim">{activity.responseYes || '-'}</Descriptions.Item>
        <Descriptions.Item label="Resposta Nao">{activity.responseNo || '-'}</Descriptions.Item>
        <Descriptions.Item label="Resposta Postergar">{activity.responsePostpone || '-'}</Descriptions.Item>
        <Descriptions.Item label="Garantir canal">{activity.ensureChannel ? 'Sim' : 'Nao'}</Descriptions.Item>
        <Descriptions.Item label="Admin e-mail">{activity.adminEmail || '-'}</Descriptions.Item>
      </Descriptions>
      <div style={{ marginTop: 16 }}>
        <Button onClick={() => navigate('/activities')}>Voltar</Button>
      </div>
    </Card>
  )
}
