import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { Button, Card, Table, Space, message, Modal } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { useNavigate } from 'react-router-dom'
import { activitiesApi } from '../api/activities'
import type { ActivityDefinition } from '../types/activity'

export function ActivityList() {
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const { data: list = [], isLoading } = useQuery({
    queryKey: ['activities'],
    queryFn: () => activitiesApi.list(),
  })

  const deleteMutation = useMutation({
    mutationFn: (id: number) => activitiesApi.delete(id),
    onSuccess: () => {
      message.success('Atividade excluída')
      queryClient.invalidateQueries({ queryKey: ['activities'] })
    },
    onError: (e: Error) => message.error(e.message),
  })

  const handleDelete = (record: ActivityDefinition) => {
    Modal.confirm({
      title: 'Excluir atividade',
      content: `Excluir "${record.label}"?`,
      okText: 'Excluir',
      okType: 'danger',
      cancelText: 'Cancelar',
      onOk: () => deleteMutation.mutate(record.id),
    })
  }

  const columns: ColumnsType<ActivityDefinition> = [
    { title: 'ID', dataIndex: 'id', width: 70 },
    { title: 'Label', dataIndex: 'label', ellipsis: true },
    { title: 'Canal', dataIndex: 'channelName', width: 140 },
    { title: 'Action ID', dataIndex: 'actionIdPrefix', width: 120 },
    { title: 'Tipo', dataIndex: 'answerTypeCode', width: 140 },
    {
      title: 'Ações',
      key: 'actions',
      width: 200,
      render: (_: unknown, record: ActivityDefinition) => (
        <Space>
          <Button size="small" onClick={() => navigate(`/activities/${record.id}`)}>
            Ver
          </Button>
          <Button size="small" type="primary" onClick={() => navigate(`/activities/${record.id}/edit`)}>
            Editar
          </Button>
          <Button size="small" danger onClick={() => handleDelete(record)}>
            Excluir
          </Button>
        </Space>
      ),
    },
  ]

  return (
    <Card
      title="Atividades"
      extra={
        <Button type="primary" onClick={() => navigate('/activities/new')}>
          Nova atividade
        </Button>
      }
    >
      <Table
        rowKey="id"
        columns={columns}
        dataSource={list}
        loading={isLoading}
        pagination={{ pageSize: 10 }}
      />
    </Card>
  )
}
