import { Button, Card, Drawer, Form, Input, Select, Space, Table, Tag, message } from 'antd';
import dayjs from 'dayjs';
import { useEffect, useMemo, useState } from 'react';
import {
  adminListSystemConfigGroups,
  adminListSystemConfigHistory,
  adminListSystemConfigItems,
  adminPublishSystemConfig,
  adminRollbackSystemConfig,
  adminSaveSystemConfigItems,
} from '../api/systemConfig';
import type { SystemConfigHistoryItem, SystemConfigItem } from '../api/types';

export function SystemConfigPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const [loading, setLoading] = useState(false);
  const [groups, setGroups] = useState<Array<{ group: string; count: number }>>([]);
  const [group, setGroup] = useState<string>();
  const [rows, setRows] = useState<SystemConfigItem[]>([]);
  const [historyRows, setHistoryRows] = useState<SystemConfigHistoryItem[]>([]);
  const [historyOpen, setHistoryOpen] = useState(false);
  const [historyKey, setHistoryKey] = useState('');
  const [editing, setEditing] = useState<SystemConfigItem | null>(null);
  const [form] = Form.useForm<SystemConfigItem>();

  const loadGroups = async () => {
    try {
      setGroups(await adminListSystemConfigGroups());
    } catch {
      setGroups([]);
    }
  };

  const loadItems = async (nextGroup = group) => {
    setLoading(true);
    try {
      setRows(await adminListSystemConfigItems(nextGroup));
    } catch (error) {
      msgApi.error((error as Error).message || '加载系统参数失败');
      setRows([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadGroups();
    void loadItems();
  }, []);

  useEffect(() => {
    void loadItems(group);
  }, [group]);

  const groupOptions = useMemo(
    () => [{ label: '全部分组', value: '' }, ...groups.map((item) => ({ label: `${item.group} (${item.count})`, value: item.group }))],
    [groups],
  );

  const openEdit = (row: SystemConfigItem) => {
    setEditing(row);
    form.setFieldsValue({ ...row, valueJson: row.valueJson ?? '' });
  };

  const openHistory = async (configKey: string) => {
    setHistoryKey(configKey);
    setHistoryOpen(true);
    try {
      setHistoryRows(await adminListSystemConfigHistory(configKey));
    } catch (error) {
      setHistoryRows([]);
      msgApi.error((error as Error).message || '加载历史失败');
    }
  };

  return (
    <div className="page-stack admin-list-console">
      {contextHolder}
      <Card
        variant="borderless"
        className="staff-filter-card"
        extra={(
          <Space>
            <Button onClick={() => void loadItems(group)}>刷新</Button>
            <Button
              type="primary"
              onClick={async () => {
                try {
                  await adminPublishSystemConfig();
                  msgApi.success('参数发布成功，已刷新运行时缓存');
                } catch (error) {
                  msgApi.error((error as Error).message || '发布失败');
                }
              }}
            >
              发布生效
            </Button>
          </Space>
        )}
      >
        <Space wrap>
          <Select
            style={{ width: 220 }}
            value={group || ''}
            options={groupOptions}
            onChange={(v) => setGroup(v || undefined)}
          />
        </Space>
      </Card>

      <Card variant="borderless" className="staff-table-card">
        <Table
          rowKey="id"
          loading={loading}
          dataSource={rows}
          scroll={{ x: 1200 }}
          pagination={{ pageSize: 20 }}
          columns={[
            { title: '参数键', dataIndex: 'configKey', width: 260 },
            { title: '分组', dataIndex: 'configGroup', width: 120 },
            { title: '类型', dataIndex: 'valueType', width: 120 },
            { title: '值', dataIndex: 'valueJson', render: (v?: string) => (v && v.length > 100 ? `${v.slice(0, 100)}...` : (v || '-')) },
            { title: '状态', dataIndex: 'enabled', width: 100, render: (v: boolean) => (v ? <Tag color="success">启用</Tag> : <Tag>停用</Tag>) },
            { title: '版本', dataIndex: 'versionNo', width: 90 },
            { title: '备注', dataIndex: 'remark', width: 180, render: (v?: string) => v || '-' },
            {
              title: '操作',
              width: 220,
              render: (_: unknown, row: SystemConfigItem) => (
                <Space size={6}>
                  <Button size="small" onClick={() => openEdit(row)}>编辑</Button>
                  <Button size="small" onClick={() => void openHistory(row.configKey)}>历史/回滚</Button>
                </Space>
              ),
            },
          ]}
        />
      </Card>

      <Drawer
        title={historyKey ? `参数历史：${historyKey}` : '参数历史'}
        width={720}
        open={historyOpen}
        onClose={() => setHistoryOpen(false)}
      >
        <Table
          rowKey="id"
          size="small"
          dataSource={historyRows}
          pagination={false}
          columns={[
            { title: '版本', dataIndex: 'versionNo', width: 80 },
            { title: '值', dataIndex: 'valueJson', render: (v?: string) => (v && v.length > 120 ? `${v.slice(0, 120)}...` : (v || '-')) },
            { title: '状态', dataIndex: 'enabled', width: 80, render: (v: boolean) => (v ? '启用' : '停用') },
            { title: '时间', dataIndex: 'createdAt', width: 180, render: (v: string) => dayjs(v).format('YYYY-MM-DD HH:mm:ss') },
            {
              title: '操作',
              width: 90,
              render: (_: unknown, row: SystemConfigHistoryItem) => (
                <Button
                  size="small"
                  onClick={async () => {
                    try {
                      await adminRollbackSystemConfig(historyKey, row.versionNo);
                      msgApi.success(`已回滚到版本 ${row.versionNo}`);
                      await loadItems(group);
                      setHistoryRows(await adminListSystemConfigHistory(historyKey));
                    } catch (error) {
                      msgApi.error((error as Error).message || '回滚失败');
                    }
                  }}
                >
                  回滚
                </Button>
              ),
            },
          ]}
        />
      </Drawer>

      <Drawer
        title={editing ? `编辑参数：${editing.configKey}` : '编辑参数'}
        width={560}
        open={!!editing}
        onClose={() => setEditing(null)}
      >
        <Form
          form={form}
          layout="vertical"
          onFinish={async (values) => {
            if (!editing) return;
            try {
              await adminSaveSystemConfigItems([{
                configKey: editing.configKey,
                configGroup: values.configGroup,
                valueType: values.valueType,
                valueJson: values.valueJson,
                enabled: values.enabled,
                remark: values.remark,
              }]);
              msgApi.success('参数已保存');
              setEditing(null);
              await loadItems(group);
            } catch (error) {
              msgApi.error((error as Error).message || '保存失败');
            }
          }}
        >
          <Form.Item label="参数键" name="configKey">
            <Input disabled />
          </Form.Item>
          <Form.Item label="分组" name="configGroup" rules={[{ required: true, message: '请输入分组' }]}>
            <Input />
          </Form.Item>
          <Form.Item label="值类型" name="valueType" rules={[{ required: true, message: '请选择值类型' }]}>
            <Select options={[{ label: 'STRING', value: 'STRING' }, { label: 'NUMBER', value: 'NUMBER' }, { label: 'BOOLEAN', value: 'BOOLEAN' }, { label: 'ARRAY', value: 'ARRAY' }, { label: 'JSON', value: 'JSON' }]} />
          </Form.Item>
          <Form.Item label="参数值(valueJson)" name="valueJson">
            <Input.TextArea rows={6} />
          </Form.Item>
          <Form.Item label="启用状态" name="enabled">
            <Select options={[{ label: '启用', value: true }, { label: '停用', value: false }]} />
          </Form.Item>
          <Form.Item label="备注" name="remark">
            <Input.TextArea rows={3} />
          </Form.Item>
          <Space>
            <Button onClick={() => setEditing(null)}>取消</Button>
            <Button type="primary" onClick={() => form.submit()}>保存</Button>
          </Space>
        </Form>
      </Drawer>
    </div>
  );
}
