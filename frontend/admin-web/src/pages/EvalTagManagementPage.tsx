import { Button, Card, Form, Input, InputNumber, Modal, Select, Space, Switch, Table, message } from 'antd';
import { useEffect, useMemo, useState } from 'react';
import {
  createWorkOrderEvalTag,
  getWorkOrderEvalTags,
  updateWorkOrderEvalTag,
  updateWorkOrderEvalTagStatus,
} from '../api/workOrder';
import type { WorkOrderEvalTagItem } from '../api/types';

const SENTIMENT_OPTIONS = [
  { label: '好评', value: 'POSITIVE' },
  { label: '差评', value: 'NEGATIVE' },
];

export function EvalTagManagementPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const [loading, setLoading] = useState(false);
  const [rows, setRows] = useState<WorkOrderEvalTagItem[]>([]);
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<WorkOrderEvalTagItem | null>(null);
  const [form] = Form.useForm();

  const load = async () => {
    setLoading(true);
    try {
      const data = await getWorkOrderEvalTags(false);
      setRows(data || []);
    } catch {
      msgApi.error('加载标签失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  const onSubmit = async () => {
    const values = await form.validateFields();
    const payload = {
      tagCode: values.tagCode,
      tagName: values.tagName,
      sentiment: values.sentiment,
      sortNo: Number(values.sortNo),
      enabled: !!values.enabled,
    } as const;
    try {
      if (editing) {
        await updateWorkOrderEvalTag(editing.id, payload);
        msgApi.success('标签已更新');
      } else {
        await createWorkOrderEvalTag(payload);
        msgApi.success('标签已创建');
      }
      setOpen(false);
      setEditing(null);
      form.resetFields();
      void load();
    } catch {
      msgApi.error('保存失败');
    }
  };

  const columns = useMemo(
    () => [
      { title: '标签编码', dataIndex: 'tagCode', width: 180 },
      { title: '标签名称', dataIndex: 'tagName', width: 160 },
      { title: '类型', dataIndex: 'sentiment', width: 100, render: (v: string) => (v === 'POSITIVE' ? '好评' : '差评') },
      { title: '排序', dataIndex: 'sortNo', width: 90 },
      {
        title: '启用',
        dataIndex: 'enabled',
        width: 90,
        render: (_: boolean, row: WorkOrderEvalTagItem) => (
          <Switch
            checked={row.enabled}
            onChange={async (checked) => {
              try {
                await updateWorkOrderEvalTagStatus(row.id, checked);
                void load();
              } catch {
                msgApi.error('状态更新失败');
              }
            }}
          />
        ),
      },
      {
        title: '操作',
        key: 'actions',
        width: 110,
        render: (_: unknown, row: WorkOrderEvalTagItem) => (
          <Button
            type="link"
            onClick={() => {
              setEditing(row);
              setOpen(true);
              form.setFieldsValue(row);
            }}
          >
            编辑
          </Button>
        ),
      },
    ],
    [],
  );

  return (
    <div className="page-stack">
      {contextHolder}
      <Card
        variant="borderless"
        extra={
          <Button
            type="primary"
            onClick={() => {
              setEditing(null);
              form.resetFields();
              form.setFieldsValue({ enabled: true, sentiment: 'POSITIVE', sortNo: 10 });
              setOpen(true);
            }}
          >
            新增标签
          </Button>
        }
      >
        <Table rowKey="id" loading={loading} columns={columns} dataSource={rows} pagination={false} />
      </Card>

      <Modal
        title={editing ? '编辑标签' : '新增标签'}
        open={open}
        onOk={() => void onSubmit()}
        onCancel={() => {
          setOpen(false);
          setEditing(null);
        }}
      >
        <Form form={form} layout="vertical">
          <Form.Item name="tagCode" label="标签编码" rules={[{ required: true, message: '请输入编码' }]}>
            <Input placeholder="如 FAST_RESPONSE" />
          </Form.Item>
          <Form.Item name="tagName" label="标签名称" rules={[{ required: true, message: '请输入名称' }]}>
            <Input placeholder="如 响应快" />
          </Form.Item>
          <Form.Item name="sentiment" label="类型" rules={[{ required: true, message: '请选择类型' }]}>
            <Select options={SENTIMENT_OPTIONS} />
          </Form.Item>
          <Space style={{ width: '100%' }}>
            <Form.Item name="sortNo" label="排序" rules={[{ required: true, message: '请输入排序' }]}>
              <InputNumber min={0} style={{ width: 120 }} />
            </Form.Item>
            <Form.Item name="enabled" label="启用" valuePropName="checked" initialValue>
              <Switch />
            </Form.Item>
          </Space>
        </Form>
      </Modal>
    </div>
  );
}
