import { useState } from 'react'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { Button, Card, Table, Space, message, Modal, Select, Form, Checkbox } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import { activitiesApi } from '../api/activities'
import { runsApi } from '../api/runs'
import type { ActivityRun, RunStatus } from '../types/run'
import type { ActivityDefinition } from '../types/activity'

const PAGE_SIZE = 20
const STATUS_OPTIONS: { value: RunStatus; label: string }[] = [
  { value: 'SCHEDULED', label: 'Agendada' },
  { value: 'RUNNING', label: 'Em execução' },
  { value: 'WAITING_ANSWER', label: 'Aguardando resposta' },
  { value: 'PAUSED', label: 'Pausada' },
  { value: 'COMPLETED', label: 'Concluída' },
  { value: 'EXPIRED', label: 'Expirada' },
]

function formatInstant(s: string | null): string {
  if (!s) return '—'
  try {
    const d = new Date(s)
    return d.toLocaleString('pt-BR')
  } catch {
    return s
  }
}

export function RunHistory() {
  const queryClient = useQueryClient()
  const [page, setPage] = useState(0)
  const [activityIdFilter, setActivityIdFilter] = useState<number | '' | undefined>()
  const [statusFilter, setStatusFilter] = useState<string | undefined>()
  const [detailRun, setDetailRun] = useState<ActivityRun | null>(null)
  const [createModalOpen, setCreateModalOpen] = useState(false)
  const [createForm] = Form.useForm<{ activityId: number; params?: string[]; startImmediately: boolean }>()

  const { data: activities = [] } = useQuery({
    queryKey: ['activities'],
    queryFn: () => activitiesApi.list(),
  })

  const { data: runs = [], isLoading } = useQuery({
    queryKey: ['runs', page, activityIdFilter, statusFilter],
    queryFn: () =>
      runsApi.list(page, PAGE_SIZE, typeof activityIdFilter === 'number' ? activityIdFilter : undefined, statusFilter),
  })

  const deleteMutation = useMutation({
    mutationFn: (id: number) => runsApi.delete(id),
    onSuccess: () => {
      message.success('Run excluída')
      queryClient.invalidateQueries({ queryKey: ['runs'] })
      setDetailRun(null)
    },
    onError: (e: Error) => message.error(e.message),
  })

  const createMutation = useMutation({
    mutationFn: (body: { activityId: number; params?: string[]; startImmediately?: boolean }) =>
      runsApi.create(body),
    onSuccess: (_, variables) => {
      message.success(variables.startImmediately !== false ? 'Run disparada' : 'Run criada (agendada)')
      queryClient.invalidateQueries({ queryKey: ['runs'] })
      setCreateModalOpen(false)
      createForm.resetFields()
    },
    onError: (e: Error) => message.error(e.message),
  })

  const startMutation = useMutation({
    mutationFn: (id: number) => runsApi.start(id),
    onSuccess: () => {
      message.success('Run iniciada')
      queryClient.invalidateQueries({ queryKey: ['runs'] })
    },
    onError: (e: Error) => message.error(e.message),
  })

  const pauseMutation = useMutation({
    mutationFn: (id: number) => runsApi.pause(id),
    onSuccess: () => {
      message.success('Run pausada')
      queryClient.invalidateQueries({ queryKey: ['runs'] })
    },
    onError: (e: Error) => message.error(e.message),
  })

  const resumeMutation = useMutation({
    mutationFn: (id: number) => runsApi.resume(id),
    onSuccess: () => {
      message.success('Run retomada')
      queryClient.invalidateQueries({ queryKey: ['runs'] })
    },
    onError: (e: Error) => message.error(e.message),
  })

  const handleDelete = (record: ActivityRun) => {
    Modal.confirm({
      title: 'Excluir run',
      content: `Excluir run #${record.id} (${record.activityLabel ?? '—'})?`,
      okText: 'Excluir',
      okType: 'danger',
      cancelText: 'Cancelar',
      onOk: () => deleteMutation.mutate(record.id),
    })
  }

  const handleCreate = () => {
    createForm.validateFields().then((values) => {
      createMutation.mutate({
        activityId: values.activityId,
        params: values.params?.length ? values.params : undefined,
        startImmediately: values.startImmediately !== false,
      })
    })
  }

  const columns: ColumnsType<ActivityRun> = [
    { title: 'ID', dataIndex: 'id', width: 70 },
    { title: 'Atividade', dataIndex: 'activityLabel', ellipsis: true, width: 180 },
    {
      title: 'Status',
      dataIndex: 'status',
      width: 140,
      render: (v: RunStatus) => STATUS_OPTIONS.find((o) => o.value === v)?.label ?? v ?? '—',
    },
    { title: 'Resposta', dataIndex: 'answer', width: 100 },
    { title: 'E-mail', dataIndex: 'respondentEmail', ellipsis: true, width: 180 },
    {
      title: 'Disparo',
      dataIndex: 'triggeredAt',
      width: 160,
      render: (v: string | null) => formatInstant(v),
    },
    {
      title: 'Expira',
      dataIndex: 'expiresAt',
      width: 160,
      render: (v: string | null) => formatInstant(v),
    },
    {
      title: 'Ações',
      key: 'actions',
      width: 260,
      fixed: 'right',
      render: (_: unknown, record: ActivityRun) => {
        const status = record.status
        return (
          <Space wrap>
            <Button size="small" onClick={() => setDetailRun(record)}>
              Ver
            </Button>
            {status === 'SCHEDULED' && (
              <Button
                size="small"
                type="primary"
                onClick={() => startMutation.mutate(record.id)}
                loading={startMutation.isPending}
              >
                Iniciar
              </Button>
            )}
            {(status === 'RUNNING' || status === 'WAITING_ANSWER') && (
              <Button
                size="small"
                onClick={() => pauseMutation.mutate(record.id)}
                loading={pauseMutation.isPending}
              >
                Pausar
              </Button>
            )}
            {status === 'PAUSED' && (
              <Button
                size="small"
                type="primary"
                onClick={() => resumeMutation.mutate(record.id)}
                loading={resumeMutation.isPending}
              >
                Retomar
              </Button>
            )}
            <Button size="small" danger onClick={() => handleDelete(record)}>
              Excluir
            </Button>
          </Space>
        )
      },
    },
  ]

  const activityOptions = activities.map((a: ActivityDefinition) => ({
    value: a.id,
    label: `${a.id} - ${a.label}`,
  }))

  return (
    <Card
      title="Histórico de runs"
      extra={
        <Button type="primary" onClick={() => setCreateModalOpen(true)}>
          Nova run
        </Button>
      }
    >
      <Space style={{ marginBottom: 16 }} wrap>
        <Select
          placeholder="Atividade"
          allowClear
          style={{ width: 260 }}
          options={[{ value: '', label: 'Todas' }, ...activityOptions]}
          value={activityIdFilter === undefined ? '' : activityIdFilter}
          onChange={(v) => setActivityIdFilter(v === '' ? undefined : (v as number))}
        />
        <Select
          placeholder="Status"
          allowClear
          style={{ width: 180 }}
          options={[
            { value: undefined, label: 'Todos' },
            ...STATUS_OPTIONS.map((o) => ({ value: o.value, label: o.label })),
          ]}
          value={statusFilter}
          onChange={setStatusFilter}
        />
      </Space>

      <Table<ActivityRun>
        rowKey="id"
        columns={columns}
        dataSource={runs}
        loading={isLoading}
        scroll={{ x: 1100 }}
        pagination={{
          current: page + 1,
          pageSize: PAGE_SIZE,
          total: runs.length < PAGE_SIZE ? page * PAGE_SIZE + runs.length : (page + 2) * PAGE_SIZE,
          showSizeChanger: false,
          showTotal: (total, range) => `${range[0]}-${range[1]} de ${total}`,
          onChange: (p) => setPage(p - 1),
        }}
      />

      <Modal
        title={`Run #${detailRun?.id}`}
        open={!!detailRun}
        onCancel={() => setDetailRun(null)}
        footer={[
          <Button key="close" onClick={() => setDetailRun(null)}>
            Fechar
          </Button>,
          detailRun && (
            <Button
              key="delete"
              danger
              onClick={() => {
                handleDelete(detailRun)
                setDetailRun(null)
              }}
            >
              Excluir
            </Button>
          ),
        ]}
      >
        {detailRun && (
          <dl style={{ display: 'grid', gridTemplateColumns: '140px 1fr', gap: '8px 16px' }}>
            <dt>ID</dt>
            <dd>{detailRun.id}</dd>
            <dt>Atividade</dt>
            <dd>{detailRun.activityLabel ?? '—'} (ID: {detailRun.activityId ?? '—'})</dd>
            <dt>Status</dt>
            <dd>{STATUS_OPTIONS.find((o) => o.value === detailRun.status)?.label ?? detailRun.status ?? '—'}</dd>
            <dt>Resposta</dt>
            <dd>{detailRun.answer ?? '—'}</dd>
            <dt>Respondente (ID)</dt>
            <dd>{detailRun.respondentUserId ?? '—'}</dd>
            <dt>E-mail</dt>
            <dd>{detailRun.respondentEmail ?? '—'}</dd>
            <dt>Disparo</dt>
            <dd>{formatInstant(detailRun.triggeredAt)}</dd>
            <dt>Expira</dt>
            <dd>{formatInstant(detailRun.expiresAt)}</dd>
            <dt>Criado</dt>
            <dd>{formatInstant(detailRun.createdAt)}</dd>
            <dt>Atualizado</dt>
            <dd>{formatInstant(detailRun.updatedAt)}</dd>
          </dl>
        )}
      </Modal>

      <Modal
        title="Nova run"
        open={createModalOpen}
        onCancel={() => setCreateModalOpen(false)}
        onOk={handleCreate}
        okText="Criar"
        confirmLoading={createMutation.isPending}
      >
        <Form form={createForm} layout="vertical" initialValues={{ activityId: undefined, startImmediately: true }}>
          <Form.Item
            name="activityId"
            label="Atividade"
            rules={[{ required: true, message: 'Selecione a atividade' }]}
          >
            <Select
              placeholder="Selecione a atividade"
              allowClear
              options={activityOptions}
              showSearch
              optionFilterProp="label"
            />
          </Form.Item>
          <Form.Item name="params" label="Parâmetros (opcional)">
            <Select
              mode="tags"
              placeholder="Parâmetros adicionais"
              style={{ width: '100%' }}
              tokenSeparators={[',']}
            />
          </Form.Item>
          <Form.Item name="startImmediately" valuePropName="checked">
            <Checkbox>Iniciar imediatamente (disparar no Slack agora; se desmarcar, cria agendada)</Checkbox>
          </Form.Item>
        </Form>
      </Modal>
    </Card>
  )
}
