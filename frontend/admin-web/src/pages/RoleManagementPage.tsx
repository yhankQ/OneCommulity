import {
  Button,
  Card,
  Form,
  Input,
  message,
  Modal,
  Popconfirm,
  Select,
  Space,
  Table,
  Tag,
  Typography,
} from 'antd';
import { useEffect, useMemo, useState } from 'react';
import {
  createRole,
  deleteRole,
  listRoles,
  updateRole,
  updateRoleStatus,
} from '../api/roles';
import type { RoleCreateRequest, RoleItem, RoleUpdateRequest, StaffStatus } from '../api/types';
import { friendlyTime } from '../utils/time';

const { Text } = Typography;

const STATUS_OPTIONS: { label: string; value: StaffStatus }[] = [
  { label: '启用', value: 'ENABLED' },
  { label: '禁用', value: 'DISABLED' },
];

const DATA_SCOPE_OPTIONS = [
  { label: '全部数据', value: 'ALL' },
  { label: '部门数据', value: 'DEPARTMENT' },
  { label: '个人数据', value: 'SELF' },
];

export function RoleManagementPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const [loading, setLoading] = useState(false);
  const [list, setList] = useState<RoleItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [status, setStatus] = useState<StaffStatus | undefined>(undefined);
  const [keyword, setKeyword] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [editOpen, setEditOpen] = useState(false);
  const [editing, setEditing] = useState<RoleItem | null>(null);
  const [creating, setCreating] = useState(false);
  const [createForm] = Form.useForm<RoleCreateRequest>();
  const [editForm] = Form.useForm<RoleUpdateRequest>();

  const loadData = async () => {
    setLoading(true);
    try {
      const res = await listRoles({
        page: page - 1,
        size,
        status,
        keyword: keyword.trim() || undefined,
      });
      setList(res.content || []);
      setTotal(res.totalElements || 0);
    } catch (error) {
      msgApi.error((error as Error).message || '加载角色列表失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadData();
  }, [page, size, status, keyword]);

  const handleCreate = async (values: RoleCreateRequest) => {
    setCreating(true);
    try {
      await createRole(values);
      msgApi.success('角色创建成功');
      setCreateOpen(false);
      createForm.resetFields();
      await loadData();
    } catch (error) {
      msgApi.error((error as Error).message);
    } finally {
      setCreating(false);
    }
  };

  const handleEdit = async (values: RoleUpdateRequest) => {
    if (!editing) return;
    try {
      await updateRole(editing.id, values);
      msgApi.success('角色更新成功');
      setEditOpen(false);
      setEditing(null);
      editForm.resetFields();
      await loadData();
    } catch (error) {
      msgApi.error((error as Error).message);
    }
  };

  const columns = useMemo(
    () => [
      { title: '角色编码', dataIndex: 'roleCode', key: 'roleCode', width: 130 },
      { title: '角色名称', dataIndex: 'roleName', key: 'roleName', width: 180 },
      {
        title: '数据权限',
        dataIndex: 'dataScope',
        key: 'dataScope',
        width: 120,
        render: (value: string) => DATA_SCOPE_OPTIONS.find((item) => item.value === value)?.label || value || '-',
      },
      {
        title: '状态',
        dataIndex: 'status',
        key: 'status',
        width: 100,
        render: (value: StaffStatus) =>
          value === 'ENABLED' ? <Tag color="success">启用</Tag> : <Tag color="error">禁用</Tag>,
      },
      {
        title: '类型',
        dataIndex: 'system',
        key: 'system',
        width: 100,
        render: (value: boolean) => (value ? <Tag color="gold">系统</Tag> : <Tag>自定义</Tag>),
      },
      {
        title: '更新时间',
        dataIndex: 'updatedAt',
        width: 120,
        render: (v?: string) => friendlyTime(v),
      },
      {
        title: '备注',
        dataIndex: 'remark',
        key: 'remark',
        render: (value: string) => value || <Text type="secondary">-</Text>,
      },
      {
        title: '操作',
        key: 'action',
        width: 280,
        render: (_: unknown, row: RoleItem) => (
          <Space size={4}>
            <Button
              size="small"
              type="text"
              onClick={() => {
                setEditing(row);
                editForm.setFieldsValue({
                  roleName: row.roleName,
                  dataScope: row.dataScope,
                  remark: row.remark,
                });
                setEditOpen(true);
              }}
            >
              编辑
            </Button>
            <Popconfirm
              title={row.status === 'ENABLED' ? '确认禁用该角色？' : '确认启用该角色？'}
              onConfirm={async () => {
                try {
                  await updateRoleStatus(row.id, {
                    status: row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED',
                  });
                  msgApi.success('状态更新成功');
                  await loadData();
                } catch (error) {
                  msgApi.error((error as Error).message);
                }
              }}
            >
              <Button size="small" type="text">
                {row.status === 'ENABLED' ? '禁用' : '启用'}
              </Button>
            </Popconfirm>
            <Popconfirm
              title={row.system ? '系统角色不能删除' : '确认删除该角色？'}
              disabled={row.system}
              onConfirm={async () => {
                try {
                  await deleteRole(row.id);
                  msgApi.success('角色删除成功');
                  await loadData();
                } catch (error) {
                  msgApi.error((error as Error).message);
                }
              }}
            >
              <Button size="small" type="text" danger disabled={row.system}>
                删除
              </Button>
            </Popconfirm>
          </Space>
        ),
      },
    ],
    [msgApi],
  );

  return (
    <div className="page-stack admin-form-console">
      {contextHolder}

      <Card variant="borderless" className="staff-filter-card">
        <div className="staff-filters">
          <Input.Search
            placeholder="搜索角色编码/名称"
            allowClear
            style={{ width: 220 }}
            onSearch={(value) => {
              setKeyword(value);
              setPage(1);
            }}
          />
          <Select
            allowClear
            style={{ width: 140 }}
            placeholder="状态筛选"
            options={STATUS_OPTIONS}
            value={status}
            onChange={(value) => {
              setStatus(value);
              setPage(1);
            }}
          />
          <Space className="staff-filter-actions">
            <Button onClick={() => void loadData()}>刷新</Button>
            <Button type="primary" onClick={() => setCreateOpen(true)}>
              新增角色
            </Button>
          </Space>
        </div>
      </Card>

      <Card variant="borderless" className="staff-table-card">
        <Table
          rowKey="id"
          loading={loading}
          columns={columns}
          dataSource={list}
          pagination={{
            current: page,
            pageSize: size,
            total,
            showSizeChanger: true,
            showQuickJumper: true,
            showTotal: (v) => `共 ${v} 条`,
            onChange: (nextPage, nextSize) => {
              setPage(nextPage);
              setSize(nextSize);
            },
          }}
        />
      </Card>

      <Modal
        title="新增角色"
        open={createOpen}
        onCancel={() => setCreateOpen(false)}
        onOk={() => createForm.submit()}
        okText="创建"
        confirmLoading={creating}
        destroyOnClose
      >
        <Form form={createForm} layout="vertical" onFinish={handleCreate}>
          <div className="form-row">
            <Form.Item label="角色编码" name="roleCode" rules={[{ required: true, message: '请输入角色编码' }]}>
              <Input placeholder="如：DISPATCHER" />
            </Form.Item>
            <Form.Item label="角色名称" name="roleName" rules={[{ required: true, message: '请输入角色名称' }]}>
              <Input placeholder="如：派工员" />
            </Form.Item>
          </div>
          <div className="form-row">
            <Form.Item label="状态" name="status" initialValue="ENABLED">
              <Select options={STATUS_OPTIONS} />
            </Form.Item>
            <Form.Item label="数据权限" name="dataScope" initialValue="SELF">
              <Select options={DATA_SCOPE_OPTIONS} />
            </Form.Item>
          </div>
          <Form.Item label="备注" name="remark">
            <Input.TextArea rows={3} />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title="编辑角色"
        open={editOpen}
        onCancel={() => setEditOpen(false)}
        onOk={() => editForm.submit()}
        okText="保存"
        destroyOnClose
      >
        <Form form={editForm} layout="vertical" onFinish={handleEdit}>
          <Form.Item label="角色名称" name="roleName" rules={[{ required: true, message: '请输入角色名称' }]}>
            <Input />
          </Form.Item>
          <Form.Item label="数据权限" name="dataScope">
            <Select options={DATA_SCOPE_OPTIONS} />
          </Form.Item>
          <Form.Item label="备注" name="remark">
            <Input.TextArea rows={3} />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
