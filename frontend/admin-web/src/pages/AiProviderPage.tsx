import { Button, Card, Form, Input, InputNumber, Modal, Popconfirm, Select, Space, Switch, Table, Tag, Typography, message } from 'antd';
import { useEffect, useMemo, useState } from 'react';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import { activateAiProvider, aiChat, deleteAiProvider, listAiProviders, saveAiProviderConfig } from '../api/ai';
import type { AiProviderCode, AiProviderConfig, AiProviderConfigSaveRequest } from '../api/types';
import { friendlyTime } from '../utils/time';

const PROVIDER_OPTIONS: Array<{ label: string; value: AiProviderCode }> = [
  { label: 'OpenAI', value: 'OPENAI' },
  { label: 'MiniMax', value: 'MINIMAX' },
];

function defaultProviderForm(providerCode: AiProviderCode): AiProviderConfigSaveRequest {
  if (providerCode === 'MINIMAX') {
    return {
      providerCode,
      baseUrl: 'https://api.minimaxi.com',
      modelName: 'abab6.5s-chat',
      enabled: true,
      active: false,
      remark: '',
    };
  }
  return {
    providerCode,
    baseUrl: 'https://api.openai.com',
    modelName: 'gpt-4o-mini',
    enabled: true,
    active: false,
    remark: '',
  };
}

function normalizeAiResult(content: string): string {
  if (!content) return '';
  if (typeof window === 'undefined' || typeof DOMParser === 'undefined') {
    return content;
  }
  const withLineBreaks = content
    .replace(/<br\s*\/?>/gi, '\n')
    .replace(/<\/(p|div|section|article|h1|h2|h3|h4|h5|h6|tr)>/gi, '\n')
    .replace(/<\/li>/gi, '\n')
    .replace(/<li[^>]*>/gi, '- ')
    .replace(/<hr[^>]*>/gi, '\n---\n');
  const doc = new DOMParser().parseFromString(withLineBreaks, 'text/html');
  const text = doc.body.textContent || '';
  return text
    .replace(/\u00a0/g, ' ')
    .replace(/\n{3,}/g, '\n\n')
    .trim();
}

export function AiProviderPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [testing, setTesting] = useState(false);
  const [providers, setProviders] = useState<AiProviderConfig[]>([]);
  const [editOpen, setEditOpen] = useState(false);
  const [creating, setCreating] = useState(false);
  const [editing, setEditing] = useState<AiProviderConfig | null>(null);
  const [editForm] = Form.useForm<AiProviderConfigSaveRequest>();
  const [testForm] = Form.useForm<{ providerCode?: AiProviderCode; prompt: string; temperature?: number; maxTokens?: number }>();
  const [testResult, setTestResult] = useState('');
  const selectedTestProviderCode = Form.useWatch('providerCode', testForm);

  const loadProviders = async () => {
    setLoading(true);
    try {
      const rows = await listAiProviders();
      setProviders(rows || []);
    } catch (error) {
      msgApi.error((error as Error).message || '加载 AI 配置失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadProviders();
  }, []);

  useEffect(() => {
    if (!providers.length) return;
    const current = testForm.getFieldValue('providerCode');
    if (current) return;
    const active = providers.find((item) => item.active);
    if (active) {
      testForm.setFieldValue('providerCode', active.providerCode);
    }
  }, [providers, testForm]);

  const openCreate = () => {
    const used = new Set(providers.map((p) => p.providerCode));
    const firstAvailable = PROVIDER_OPTIONS.find((x) => !used.has(x.value))?.value || 'OPENAI';
    setCreating(true);
    setEditing(null);
    editForm.setFieldsValue({
      ...defaultProviderForm(firstAvailable),
      apiKey: '',
    });
    setEditOpen(true);
  };

  const openEdit = (row: AiProviderConfig) => {
    setCreating(false);
    setEditing(row);
    editForm.setFieldsValue({
      providerCode: row.providerCode,
      baseUrl: row.baseUrl,
      modelName: row.modelName,
      enabled: row.enabled,
      active: row.active,
      remark: row.remark,
      apiKey: '',
    });
    setEditOpen(true);
  };

  const columns = useMemo(
    () => [
      {
        title: '模型供应商',
        dataIndex: 'providerCode',
        width: 130,
        render: (v: AiProviderCode) => (v === 'OPENAI' ? 'OpenAI' : 'MiniMax'),
      },
      { title: '接口地址', dataIndex: 'baseUrl', ellipsis: true },
      { title: '模型', dataIndex: 'modelName', width: 200 },
      {
        title: 'API Key',
        width: 130,
        render: (_: unknown, row: AiProviderConfig) => (row.apiKeyConfigured ? '已配置' : '未配置'),
      },
      {
        title: '状态',
        width: 160,
        render: (_: unknown, row: AiProviderConfig) => (
          <Space size={6}>
            {row.enabled ? <Tag color="success">启用</Tag> : <Tag color="default">禁用</Tag>}
            {row.active ? <Tag color="blue">当前生效</Tag> : null}
          </Space>
        ),
      },
      { title: '更新时间', dataIndex: 'updatedAt', width: 160, render: (v?: string) => friendlyTime(v) },
      {
        title: '操作',
        width: 300,
        render: (_: unknown, row: AiProviderConfig) => (
          <Space size={4}>
            <Button size="small" type="text" onClick={() => openEdit(row)}>
              编辑
            </Button>
            <Button
              size="small"
              type="text"
              disabled={row.active}
              onClick={async () => {
                try {
                  await activateAiProvider(row.providerCode);
                  msgApi.success('已切换生效供应商');
                  await loadProviders();
                } catch (error) {
                  msgApi.error((error as Error).message || '切换失败');
                }
              }}
            >
              设为生效
            </Button>
            <Popconfirm
              title={`确认删除 ${row.providerCode === 'OPENAI' ? 'OpenAI' : 'MiniMax'} 配置？`}
              description="删除后不可恢复。若为当前生效供应商，请先切换到其他供应商。"
              okText="删除"
              cancelText="取消"
              onConfirm={async () => {
                try {
                  await deleteAiProvider(row.providerCode);
                  msgApi.success('供应商配置已删除');
                  await loadProviders();
                } catch (error) {
                  msgApi.error((error as Error).message || '删除失败');
                }
              }}
            >
              <Button size="small" type="text" danger>
                删除
              </Button>
            </Popconfirm>
          </Space>
        ),
      },
    ],
    [msgApi, providers],
  );

  const providerUsed = useMemo(() => new Set(providers.map((p) => p.providerCode)), [providers]);
  const activeProvider = useMemo(() => providers.find((item) => item.active) || null, [providers]);
  const testingProvider = useMemo(() => {
    if (selectedTestProviderCode) {
      return providers.find((item) => item.providerCode === selectedTestProviderCode) || null;
    }
    return activeProvider;
  }, [activeProvider, providers, selectedTestProviderCode]);

  return (
    <div className="page-stack admin-form-console ai-provider-console">
      {contextHolder}
      <Card variant="borderless" className="staff-filter-card">
        <Space wrap>
          <Typography.Text type="secondary">
            支持 OpenAI 与 MiniMax（OpenAI 兼容）配置、切换与测试。Base URL 请不要带 `/v1`。
          </Typography.Text>
          <Button onClick={() => void loadProviders()} loading={loading}>
            刷新
          </Button>
          <Button type="primary" onClick={openCreate} disabled={providerUsed.size >= PROVIDER_OPTIONS.length}>
            新增模型供应商
          </Button>
        </Space>
      </Card>

      <Card variant="borderless" className="staff-table-card">
        <Table rowKey="id" loading={loading} columns={columns} dataSource={providers} pagination={false} />
      </Card>

      <Card variant="borderless" className="staff-table-card ai-test-card" title="AI 调用测试">
        <Form
          form={testForm}
          layout="vertical"
          onFinish={async (values) => {
            setTesting(true);
            try {
              const result = await aiChat({
                providerCode: values.providerCode,
                prompt: values.prompt,
                temperature: values.temperature,
                maxTokens: values.maxTokens,
              });
              setTestResult(normalizeAiResult(result.content || ''));
              msgApi.success(`调用成功（${result.providerCode} / ${result.modelName}）`);
            } catch (error) {
              msgApi.error((error as Error).message || 'AI 调用失败');
            } finally {
              setTesting(false);
            }
          }}
        >
          <div className="form-row">
            <Form.Item label="测试供应商" name="providerCode" tooltip="默认已填当前生效供应商">
              <Select allowClear options={PROVIDER_OPTIONS} />
            </Form.Item>
            <Form.Item label="测试模型（已生效）">
              <Input value={testingProvider?.modelName || '-'} readOnly />
            </Form.Item>
          </div>
          <div className="form-row">
            <Form.Item label="温度系数（temperature）" name="temperature">
              <InputNumber min={0} max={2} step={0.1} style={{ width: '100%' }} />
            </Form.Item>
            <Form.Item label="最大返回 Token（maxTokens）" name="maxTokens">
              <InputNumber min={1} max={8192} style={{ width: '100%' }} />
            </Form.Item>
          </div>
          <div className="form-row">
            <Form.Item label=" " colon={false}>
              <Space>
                <Button type="primary" htmlType="submit" loading={testing}>
                  发送测试
                </Button>
                <Button onClick={() => setTestResult('')}>清空结果</Button>
              </Space>
            </Form.Item>
          </div>
          <Form.Item
            label="提示词（Prompt）"
            name="prompt"
            rules={[{ required: true, message: '请输入测试提示词' }]}
            initialValue="请用一句话介绍 OneCommunity 物业系统。"
          >
            <Input.TextArea rows={4} />
          </Form.Item>
        </Form>
        <Card size="small" className="ai-test-result-card" title="返回结果" style={{ marginTop: 10 }}>
          {testResult ? (
            <div className="ai-test-result-content" style={{ overflowX: 'auto' }}>
              <ReactMarkdown remarkPlugins={[remarkGfm]}>{testResult}</ReactMarkdown>
            </div>
          ) : (
            <Typography.Paragraph style={{ marginBottom: 0 }}>-</Typography.Paragraph>
          )}
        </Card>
      </Card>

      <Modal
        title={creating ? '新增模型供应商配置' : `编辑供应商：${editing?.providerCode || ''}`}
        open={editOpen}
        onCancel={() => setEditOpen(false)}
        onOk={() => editForm.submit()}
        confirmLoading={saving}
      >
        <Form
          form={editForm}
          layout="vertical"
          onFinish={async (values) => {
            setSaving(true);
            try {
              const payload: AiProviderConfigSaveRequest = {
                providerCode: values.providerCode!,
                baseUrl: values.baseUrl!,
                modelName: values.modelName!,
                enabled: values.enabled,
                active: values.active,
                remark: values.remark,
              };
              if (values.apiKey) {
                payload.apiKey = values.apiKey;
              }
              await saveAiProviderConfig(payload);
              msgApi.success(creating ? '模型供应商新增成功' : '供应商配置保存成功');
              setEditOpen(false);
              await loadProviders();
            } catch (error) {
              msgApi.error((error as Error).message || '保存失败');
            } finally {
              setSaving(false);
            }
          }}
        >
          <Form.Item label="模型供应商" name="providerCode" rules={[{ required: true, message: '请选择模型供应商' }]}> 
            <Select
              options={PROVIDER_OPTIONS.map((x) => ({
                ...x,
                disabled: creating ? providerUsed.has(x.value) : true,
              }))}
              disabled={!creating}
              onChange={(value: AiProviderCode) => {
                const defaults = defaultProviderForm(value);
                editForm.setFieldsValue({
                  ...defaults,
                  apiKey: editForm.getFieldValue('apiKey'),
                });
              }}
            />
          </Form.Item>
          <Form.Item label="接口地址（Base URL）" name="baseUrl" rules={[{ required: true, message: '请输入接口地址' }]}>
            <Input placeholder="如：https://api.openai.com 或 https://api.minimaxi.com" />
          </Form.Item>
          <Form.Item label="模型" name="modelName" rules={[{ required: true, message: '请输入模型名称' }]}>
            <Input placeholder="如：gpt-4o-mini / abab6.5s-chat" />
          </Form.Item>
          <Form.Item
            label="API Key"
            name="apiKey"
            tooltip="配置后不会回显；留空表示不修改现有 Key（新增时必须填写）"
            rules={creating ? [{ required: true, message: '新增时必须填写 API Key' }] : undefined}
          >
            <Input.Password placeholder="请输入 API Key（不会回显）" />
          </Form.Item>
          <div className="form-row">
            <Form.Item label="启用" name="enabled" valuePropName="checked" initialValue={true}>
              <Switch />
            </Form.Item>
            <Form.Item label="设为生效" name="active" valuePropName="checked">
              <Switch />
            </Form.Item>
          </div>
          <Form.Item label="备注" name="remark">
            <Input.TextArea rows={3} />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}

export default AiProviderPage;
