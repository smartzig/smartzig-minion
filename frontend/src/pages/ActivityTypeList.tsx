import { useQuery } from '@tanstack/react-query'
import { Card, Table } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { activityTypesApi } from '../api/activityTypes'
import type { ActivityType } from '../types/activity'

/** Tipos de atividade são cadastrados somente via código; esta tela apenas exibe. */
export function ActivityTypeList() {
  const { data: list = [], isLoading } = useQuery({
    queryKey: ['activity-types'],
    queryFn: () => activityTypesApi.list(),
  })

  const columns: ColumnsType<ActivityType> = [
    { title: 'ID', dataIndex: 'id', width: 80 },
    { title: 'Code', dataIndex: 'code', width: 180 },
    { title: 'Label', dataIndex: 'label' },
  ]

  return (
    <Card title="Tipos de atividade (somente leitura)">
      <Table
        rowKey="id"
        columns={columns}
        dataSource={list}
        loading={isLoading}
        pagination={false}
      />
    </Card>
  )
}
