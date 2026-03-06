import {
  Button,
  Card,
  Form,
  Input,
  InputNumber,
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
  createDepartment,
  deleteDepartment,
  listDepartments,
  updateDepartment,
  updateDepartmentStatus,
} from '../api/departments';
import type {
  DepartmentCreateRequest,
  DepartmentItem,
  DepartmentUpdateRequest,
  StaffStatus,
} from '../api/types';
import { friendlyTime } from '../utils/time';

const { Text } = Typography;

const STATUS_OPTIONS: { label: string; value: StaffStatus }[] = [
  { label: '启用', value: 'ENABLED' },
  { label: '禁用', value: 'DISABLED' },
];

export function DepartmentManagementPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const [loading, setLoading] = useState(false);
  const [list, setList] = useState<DepartmentItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(10);
  const [status, setStatus] = useState<StaffStatus | undefined>();
  const [keyword, setKeyword] = useState('');
  const [createOpen, setCreateOpen] = useState(false);
  const [editOpen, setEditOpen] = useState(false);
  const [creating, setCreating] = useState(false);
  const [editing, setEditing] = useState<DepartmentItem | null>(null);
  const [parentOptions, setParentOptions] = useState<Array<{ label: string; value: number }>>([]);
  const [createForm] = Form.useForm<DepartmentCreateRequest>();
  const [editForm] = Form.useForm<DepartmentUpdateRequest>();

  const loadParentOptions = async () => {
    try {
      const res = await listDepartments({ page: 0, size: 500 });
      const options = (res.content || []).map((item) => ({
        label: `${item.deptName} (${item.deptCode})`,
        value: item.id,
      }));
      setParentOptions(options);
    } catch {
      setParentOptions([]);
    }
  };

  const loadData = async () => {
    setLoading(true);
    try {
      const res = await listDepartments({
        page: page - 1,
        size,
        status,
        keyword: keyword.trim() || undefined,
      });
      setList(res.content || []);
      setTotal(res.totalElements || 0);
    } catch (error) {
      msgApi.error((error as Error).message || '加载部门列表失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadData();
  }, [page, size, status, keyword]);

  useEffect(() => {
    void loadParentOptions();
  }, []);

  const handleCreate = async (values: DepartmentCreateRequest) => {
    setCreating(true);
    try {
      await createDepartment(values);
      msgApi.success('部门创建成功');
      setCreateOpen(false);
      createForm.resetFields();
      await loadData();
    } catch (error) {
      msgApi.error((error as Error).message);
    } finally {
      setCreating(false);
    }
  };

  const handleEdit = async (values: DepartmentUpdateRequest) => {
    if (!editing) return;
    try {
      await updateDepartment(editing.id, values);
      msgApi.success('部门更新成功');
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
      { title: '部门编码', dataIndex: 'deptCode', key: 'deptCode', width: 140 },
      { title: '部门名称', dataIndex: 'deptName', key: 'deptName', width: 180 },
      { title: '排序', dataIndex: 'sortNo', key: 'sortNo', width: 90 },
      {
        title: '状态',
        dataIndex: 'status',
        key: 'status',
        width: 100,
        render: (value: StaffStatus) =>
          value === 'ENABLED' ? <Tag color="success">启用</Tag> : <Tag color="error">禁用</Tag>,
      },
      {
        title: '创建时间',
        dataIndex: 'createdAt',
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
        width: 260,
        render: (_: unknown, row: DepartmentItem) => (
          <Space size={4}>
            <Button
              size="small"
              type="text"
              onClick={() => {
                setEditing(row);
                editForm.setFieldsValue({
                  deptName: row.deptName,
                  parentId: row.parentId ?? undefined,
                  sortNo: row.sortNo,
                  remark: row.remark,
                });
                setEditOpen(true);
              }}
            >
              编辑
            </Button>
            <Popconfirm
              title={row.status === 'ENABLED' ? '确认禁用该部门？' : '确认启用该部门？'}
              onConfirm={async () => {
                try {
                  await updateDepartmentStatus(row.id, {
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
              title="确认删除该部门？"
              onConfirm={async () => {
                try {
                  await deleteDepartment(row.id);
                  msgApi.success('部门删除成功');
                  await loadData();
                } catch (error) {
                  msgApi.error((error as Error).message);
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
    [msgApi],
  );

  return (
    <div className="page-stack admin-form-console">
      {contextHolder}

      <Card variant="borderless" className="staff-filter-card">
        <div className="staff-filters">
          <Input.Search
            placeholder="搜索部门编码/名称"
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
              新增部门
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
        title="新增部门"
        open={createOpen}
        onCancel={() => setCreateOpen(false)}
        onOk={() => createForm.submit()}
        okText="创建"
        confirmLoading={creating}
        destroyOnClose
      >
        <Form form={createForm} layout="vertical" onFinish={handleCreate}>
          <div className="form-row">
            <Form.Item label="部门编码" name="deptCode" rules={[{ required: true, message: '请输入部门编码' }]}>
              <Input placeholder="如：CUSTOMER_SERVICE" />
            </Form.Item>
            <Form.Item label="部门名称" name="deptName" rules={[{ required: true, message: '请输入部门名称' }]}>
              <Input placeholder="如：客服部" />
            </Form.Item>
          </div>
          <div className="form-row">
            <Form.Item label="父级部门" name="parentId">
              <Select
                allowClear
                placeholder="不选则为顶级部门"
                options={parentOptions}
              />
            </Form.Item>
            <Form.Item label="排序" name="sortNo" initialValue={0}>
              <InputNumber style={{ width: '100%' }} min={0} />
            </Form.Item>
          </div>
          <Form.Item label="状态" name="status" initialValue="ENABLED">
            <Select options={STATUS_OPTIONS} />
          </Form.Item>
          <Form.Item label="备注" name="remark">
            <Input.TextArea rows={3} />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title="编辑部门"
        open={editOpen}
        onCancel={() => setEditOpen(false)}
        onOk={() => editForm.submit()}
        okText="保存"
        destroyOnClose
      >
        <Form form={editForm} layout="vertical" onFinish={handleEdit}>
          <Form.Item label="部门名称" name="deptName" rules={[{ required: true, message: '请输入部门名称' }]}>
            <Input />
          </Form.Item>
          <div className="form-row">
            <Form.Item label="父级部门" name="parentId">
              <Select
                allowClear
                placeholder="不选则为顶级部门"
                options={parentOptions.filter((option) => option.value !== editing?.id)}
              />
            </Form.Item>
            <Form.Item label="排序" name="sortNo">
              <InputNumber style={{ width: '100%' }} min={0} />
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
