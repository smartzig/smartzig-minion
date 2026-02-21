import { useEffect } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { useQuery, useMutation, useQueryClient } from '@tanstack/react-query'
import { Card, Form, Input, InputNumber, Select, Switch, Button, message } from 'antd'
import { activitiesApi } from '../api/activities'
import { activityTypesApi } from '../api/activityTypes'
import type { ActivityDefinitionRequest } from '../types/activity'

export function ActivityForm() {
  const { id } = useParams<{ id: string }>()
  const isEdit = id !== 'new' && id != null
  const numericId = isEdit ? parseInt(id, 10) : 0
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const [form] = Form.useForm<ActivityDefinitionRequest>()

  const { data: types = [] } = useQuery({
    queryKey: ['activity-types'],
    queryFn: () => activityTypesApi.list(),
  })

  const { data: activity, isLoading } = useQuery({
    queryKey: ['activity', numericId],
    queryFn: () => activitiesApi.get(numericId),
    enabled: isEdit,
  })

  useEffect(() => {
    if (isEdit && activity) {
      form.setFieldsValue({
        label: activity.label,
        dsType: activity.dsType,
        cronjob: activity.cronjob,
        expirationMinutes: activity.expirationMinutes,
        channelName: activity.channelName,
        answerTypeId: activity.answerTypeId,
        actionIdPrefix: activity.actionIdPrefix,
        responseYes: activity.responseYes,
        responseNo: activity.responseNo,
        responsePostpone: activity.responsePostpone,
        ensureChannel: activity.ensureChannel,
        adminEmail: activity.adminEmail,
      })
    }
  }, [isEdit, activity, form])

  const createMutation = useMutation({
    mutationFn: (values: ActivityDefinitionRequest) => activitiesApi.create(values),
    onSuccess: () => {
      message.success('Atividade criada')
      queryClient.invalidateQueries({ queryKey: ['activities'] })
      navigate('/activities')
    },
    onError: (e: Error) => message.error(e.message),
  })

  const updateMutation = useMutation({
    mutationFn: (values: ActivityDefinitionRequest) => activitiesApi.update(numericId, values),
    onSuccess: () => {
      message.success('Atividade atualizada')
      queryClient.invalidateQueries({ queryKey: ['activities'] })
      queryClient.invalidateQueries({ queryKey: ['activity', numericId] })
      navigate('/activities')
    },
    onError: (e: Error) => message.error(e.message),
  })

  const onFinish = (values: ActivityDefinitionRequest) => {
    const payload = {
      ...values,
      cronjob: values.cronjob ?? '',
      responseYes: values.responseYes ?? '',
      responseNo: values.responseNo ?? '',
      responsePostpone: values.responsePostpone ?? '',
      adminEmail: values.adminEmail ?? '',
    }
    if (isEdit) updateMutation.mutate(payload)
    else createMutation.mutate(payload)
  }

  if (isEdit && isLoading) return <Card loading />

  return (
    <Card title={isEdit ? 'Editar atividade' : 'Nova atividade'}>
      <Form
        form={form}
        layout="vertical"
        onFinish={onFinish}
        initialValues={{
          dsType: 'HOME',
          expirationMinutes: 60,
          ensureChannel: false,
        }}
      >
        <Form.Item name="label" label="Label" rules={[{ required: true }]}>
          <Input placeholder="Ex.: Você regou a planta *{0}*?" />
        </Form.Item>
        <Form.Item name="dsType" label="Tipo (domínio)" rules={[{ required: true }]}>
          <Select options={[{ value: 'HOME', label: 'HOME' }, { value: 'WORK', label: 'WORK' }]} />
        </Form.Item>
        <Form.Item name="cronjob" label="Cronjob">
          <Input placeholder="0 9 * * *" />
        </Form.Item>
        <Form.Item name="expirationMinutes" label="Expiração (min)" rules={[{ required: true }]}>
          <InputNumber min={1} style={{ width: '100%' }} />
        </Form.Item>
        <Form.Item name="channelName" label="Canal Slack" rules={[{ required: true }]}>
          <Input placeholder="water-plants" />
        </Form.Item>
        <Form.Item name="answerTypeId" label="Tipo de resposta" rules={[{ required: true }]}>
          <Select
            options={types.map((t) => ({ value: t.id, label: `${t.code} - ${t.label}` }))}
            placeholder="Selecione"
          />
        </Form.Item>
        <Form.Item name="actionIdPrefix" label="Action ID prefix" rules={[{ required: true }]}>
          <Input placeholder="water" />
        </Form.Item>
        <Form.Item name="responseYes" label="Resposta Sim">
          <Input />
        </Form.Item>
        <Form.Item name="responseNo" label="Resposta Não">
          <Input />
        </Form.Item>
        <Form.Item name="responsePostpone" label="Resposta Postergar">
          <Input />
        </Form.Item>
        <Form.Item name="ensureChannel" label="Garantir canal" valuePropName="checked">
          <Switch />
        </Form.Item>
        <Form.Item name="adminEmail" label="Admin e-mail">
          <Input type="email" />
        </Form.Item>
        <Form.Item>
          <Button type="primary" htmlType="submit" loading={createMutation.isPending || updateMutation.isPending}>
            {isEdit ? 'Salvar' : 'Criar'}
          </Button>
          <Button style={{ marginLeft: 8 }} onClick={() => navigate('/activities')}>
            Cancelar
          </Button>
        </Form.Item>
      </Form>
    </Card>
  )
}
