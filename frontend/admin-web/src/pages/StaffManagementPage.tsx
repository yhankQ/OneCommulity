import {
  Avatar,
  Button,
  Card,
  Drawer,
  Empty,
  Form,
  Input,
  Modal,
  Popconfirm,
  Select,
  Space,
  Table,
  Tag,
  Timeline,
  Typography,
  message,
} from 'antd';
import dayjs from 'dayjs';
import { useEffect, useMemo, useRef, useState } from 'react';
import { listDepartments } from '../api/departments';
import { listRoles } from '../api/roles';
import {
  batchUpdateStatus,
  createStaff,
  deleteStaff,
  exportStaff,
  getStaffById,
  getStaffLogs,
  listStaff,
  resetPassword,
  updateStaff,
  updateStaffStatus,
} from '../api/staff';
import { DetailActionBar } from '../components/DetailActionBar';
import type {
  AdminRole,
  AdminStaffItem,
  DepartmentItem,
  RoleItem,
  StaffOperationLog,
  StaffStatus,
} from '../api/types';
import { usePageDraft } from '../hooks/usePageDraft';
import { readSession } from '../session';
import { exportRowsToExcel } from '../utils/excel';
import { friendlyTime } from '../utils/time';

const { Text } = Typography;

const STATUS_OPTIONS = [
  { label: '启用', value: 'ENABLED' },
  { label: '禁用', value: 'DISABLED' },
] as const;

const OPERATION_TYPE_MAP: Record<string, { color: string; label: string }> = {
  CREATE: { color: 'green', label: '创建' },
  UPDATE: { color: 'blue', label: '更新' },
  DELETE: { color: 'red', label: '删除' },
  RESET_PASSWORD: { color: 'orange', label: '重置密码' },
  STATUS_CHANGE: { color: 'purple', label: '状态变更' },
  BATCH_STATUS_CHANGE: { color: 'gold', label: '批量状态变更' },
};

export function StaffManagementPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const [loading, setLoading] = useState(false);
  const [list, setList] = useState<AdminStaffItem[]>([]);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(20);
  const [total, setTotal] = useState(0);

  const [keyword, setKeyword] = useState('');
  const [role, setRole] = useState<AdminRole | undefined>();
  const [status, setStatus] = useState<StaffStatus | undefined>();

  const [roleOptions, setRoleOptions] = useState<{ label: string; value: string }[]>([]);
  const [deptOptions, setDeptOptions] = useState<{ label: string; value: string }[]>([]);

  const [selectedRowKeys, setSelectedRowKeys] = useState<React.Key[]>([]);
  const [editingStaff, setEditingStaff] = useState<AdminStaffItem | null>(null);
  const [logs, setLogs] = useState<StaffOperationLog[]>([]);

  const [createOpen, setCreateOpen] = useState(false);
  const [editOpen, setEditOpen] = useState(false);
  const [resetPwdOpen, setResetPwdOpen] = useState(false);
  const [logOpen, setLogOpen] = useState(false);

  const [createForm] = Form.useForm();
  const [editForm] = Form.useForm();
  const [resetPwdForm] = Form.useForm();
  const session = readSession();
  const draftTimerRef = useRef<number | null>(null);
  const { saveDraft, restoreDraft, clearDraft } = usePageDraft<Record<string, unknown>>({
    userId: session?.userId,
    pageKey: 'staff',
    formKey: 'staff-form',
  });

  const roleLabelMap = useMemo(
    () => roleOptions.reduce<Record<string, string>>((acc, cur) => ({ ...acc, [cur.value]: cur.label }), {}),
    [roleOptions],
  );

  const isSuperAdmin = (row: { role?: string }) => row.role === 'ADMIN';

  const loadBaseOptions = async () => {
    try {
      const [roles, depts] = await Promise.all([
        listRoles({ page: 0, size: 200 }),
        listDepartments({ page: 0, size: 200, status: 'ENABLED' }),
      ]);
      setRoleOptions((roles.content || []).map((x: RoleItem) => ({ label: x.roleName, value: x.roleCode })));
      setDeptOptions((depts.content || []).map((x: DepartmentItem) => ({ label: x.deptName, value: x.deptName })));
    } catch {
      setRoleOptions([]);
      setDeptOptions([]);
    }
  };

  const loadData = async (nextPage = page, nextSize = pageSize) => {
    setLoading(true);
    try {
      const res = await listStaff({
        page: nextPage - 1,
        size: nextSize,
        role,
        status,
        keyword: keyword || undefined,
      });
      setList(res.content || []);
      setTotal(res.totalElements || 0);
      setPage(nextPage);
      setPageSize(nextSize);
    } catch (error) {
      msgApi.error((error as Error).message || '加载人员列表失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadBaseOptions();
    void loadData(1, pageSize);
  }, []);

  useEffect(() => {
    if (createOpen) {
      const restored = restoreDraft();
      if (restored) createForm.setFieldsValue(restored as object);
    }
  }, [createOpen, createForm, restoreDraft]);

  useEffect(() => {
    if (editOpen) {
      const restored = restoreDraft();
      if (restored) editForm.setFieldsValue({ ...(editForm.getFieldsValue(true) as object), ...(restored as object) });
    }
  }, [editOpen, editForm, restoreDraft]);

  useEffect(() => {
    if (!createOpen && !editOpen) return;
    if (draftTimerRef.current) window.clearTimeout(draftTimerRef.current);
    draftTimerRef.current = window.setTimeout(() => {
      if (createOpen) {
        saveDraft(createForm.getFieldsValue(true));
        return;
      }
      if (editOpen) {
        saveDraft(editForm.getFieldsValue(true));
      }
    }, 3000);
    return () => {
      if (draftTimerRef.current) window.clearTimeout(draftTimerRef.current);
    };
  }, [createOpen, editOpen, createForm, editForm, saveDraft]);

  useEffect(() => {
    const handler = (event: Event) => {
      const custom = event as CustomEvent<{ pageKey?: string; targetId?: number }>;
      if (custom.detail?.pageKey !== 'staff' || !custom.detail?.targetId) return;
      void (async () => {
        try {
          const staff = await getStaffById(custom.detail.targetId as number);
          setEditingStaff(staff);
          editForm.setFieldsValue(staff);
          setEditOpen(true);
        } catch {
          msgApi.warning('目标员工不存在或无法打开');
        }
      })();
    };
    window.addEventListener('oc-admin-open-target', handler as EventListener);
    return () => window.removeEventListener('oc-admin-open-target', handler as EventListener);
  }, [editForm, msgApi]);

  const openLogs = async (id: number) => {
    try {
      const data = await getStaffLogs(id, 0, 100);
      setLogs(data.content || []);
      setLogOpen(true);
    } catch (error) {
      msgApi.error((error as Error).message || '加载日志失败');
    }
  };

  const columns = [
    {
      title: '姓名',
      dataIndex: 'name',
      width: 180,
      render: (name: string, row: AdminStaffItem) => (
        <Space>
          <Avatar style={{ backgroundColor: '#0f766e' }}>{name?.charAt(0) || '?'}</Avatar>
          <div>
            <Text strong>{name || '-'}</Text>
            <div>
              <Text type="secondary">{row.mobile || '-'}</Text>
            </div>
          </div>
        </Space>
      ),
    },
    {
      title: '角色',
      dataIndex: 'role',
      width: 120,
      render: (v: string) => <Tag color="blue">{roleLabelMap[v] || '未知角色'}</Tag>,
    },
    {
      title: '状态',
      dataIndex: 'status',
      width: 100,
      render: (v: StaffStatus) => (v === 'ENABLED' ? <Tag color="green">启用</Tag> : <Tag color="red">禁用</Tag>),
    },
    { title: '部门', dataIndex: 'department', width: 120, render: (v?: string) => v || '-' },
    { title: '负责楼栋', dataIndex: 'buildings', width: 160, render: (v?: string) => v || '-' },
    {
      title: '最后登录',
      dataIndex: 'lastLoginAt',
      width: 180,
      render: (v?: string) => friendlyTime(v),
    },
    {
      title: '操作',
      width: 330,
      render: (_: unknown, row: AdminStaffItem) => (
        <Space size={4}>
          <Button
            size="small"
            onClick={() => {
              setEditingStaff(row);
              editForm.setFieldsValue(row);
              setEditOpen(true);
            }}
          >
            编辑
          </Button>
          <Button
            size="small"
            onClick={async () => {
              if (isSuperAdmin(row)) {
                msgApi.warning('超级管理员不可禁用或删除');
                return;
              }
              const next: StaffStatus = row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED';
              await updateStaffStatus(row.id, { status: next });
              msgApi.success(next === 'ENABLED' ? '已启用' : '已禁用');
              await loadData(page, pageSize);
            }}
          >
            {row.status === 'ENABLED' ? '禁用' : '启用'}
          </Button>
          <Button
            size="small"
            onClick={() => {
              setEditingStaff(row);
              setResetPwdOpen(true);
            }}
          >
            重置密码
          </Button>
          <Button size="small" onClick={() => void openLogs(row.id)}>
            日志
          </Button>
          <Popconfirm
            title="确认删除该员工吗？"
            onConfirm={async () => {
              if (isSuperAdmin(row)) {
                msgApi.warning('超级管理员不可禁用或删除');
                return;
              }
              await deleteStaff(row.id);
              msgApi.success('删除成功');
              await loadData(page, pageSize);
            }}
          >
            <Button size="small" danger>
              删除
            </Button>
          </Popconfirm>
        </Space>
      ),
    },
  ];

  return (
    <div className="page-stack admin-form-console">
      {contextHolder}

      <Card variant="borderless" className="staff-filter-card">
        <Space wrap>
          <Input
            placeholder="搜索姓名/手机号/部门"
            style={{ width: 240 }}
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
          />
          <Select
            allowClear
            placeholder="角色筛选"
            style={{ width: 150 }}
            options={roleOptions}
            value={role}
            onChange={(v) => setRole(v as AdminRole)}
          />
          <Select
            allowClear
            placeholder="状态筛选"
            style={{ width: 130 }}
            options={STATUS_OPTIONS as unknown as { label: string; value: string }[]}
            value={status}
            onChange={(v) => setStatus(v as StaffStatus)}
          />
          <Button type="primary" onClick={() => void loadData(1, pageSize)}>
            查询
          </Button>
          <Button onClick={() => setCreateOpen(true)}>新增员工</Button>
          <Button
            onClick={async () => {
              if (!selectedRowKeys.length) {
                msgApi.warning('请先选择员工');
                return;
              }
              const blocked = list.some((x) => selectedRowKeys.includes(x.id) && isSuperAdmin(x));
              if (blocked) {
                msgApi.warning('超级管理员不可禁用或删除，已阻止批量状态变更');
                return;
              }
              await batchUpdateStatus(selectedRowKeys as number[], 'ENABLED');
              msgApi.success('批量启用成功');
              setSelectedRowKeys([]);
              await loadData(page, pageSize);
            }}
          >
            批量启用
          </Button>
          <Button
            onClick={async () => {
              if (!selectedRowKeys.length) {
                msgApi.warning('请先选择员工');
                return;
              }
              const blocked = list.some((x) => selectedRowKeys.includes(x.id) && isSuperAdmin(x));
              if (blocked) {
                msgApi.warning('超级管理员不可禁用或删除，已阻止批量状态变更');
                return;
              }
              await batchUpdateStatus(selectedRowKeys as number[], 'DISABLED');
              msgApi.success('批量禁用成功');
              setSelectedRowKeys([]);
              await loadData(page, pageSize);
            }}
          >
            批量禁用
          </Button>
          <Button
            onClick={async () => {
              const data = await exportStaff({ role, status });
              exportRowsToExcel(
                `员工列表_${dayjs().format('YYYY-MM-DD')}`,
                ['姓名', '手机号', '角色', '状态', '部门', '楼栋', '微信绑定', '创建时间'],
                data.map((x) => [
                  x.name || '-',
                  x.mobile || '-',
                  x.role || '-',
                  x.status === 'ENABLED' ? '启用' : '禁用',
                  x.department || '-',
                  x.buildings || '-',
                  x.wechatBound ? '是' : '否',
                  x.createdAt ? dayjs(x.createdAt).format('YYYY-MM-DD HH:mm:ss') : '-',
                ]),
              );
              msgApi.success('导出成功');
            }}
          >
            导出 Excel
          </Button>
        </Space>
      </Card>

      <Card variant="borderless" className="staff-table-card">
        <Table
          rowKey="id"
          loading={loading}
          columns={columns}
          dataSource={list}
          rowSelection={{ selectedRowKeys, onChange: setSelectedRowKeys }}
          pagination={{
            current: page,
            pageSize,
            total,
            showSizeChanger: true,
            onChange: (p, s) => void loadData(p, s),
          }}
        />
      </Card>

      <Modal
        title="新增员工"
        open={createOpen}
        onCancel={() => setCreateOpen(false)}
        onOk={() => createForm.submit()}
        destroyOnClose
      >
        <Form
          form={createForm}
          layout="vertical"
          onFinish={async (values) => {
            await createStaff(values);
            msgApi.success('创建成功');
            setCreateOpen(false);
            createForm.resetFields();
            clearDraft();
            await loadData(1, pageSize);
          }}
        >
          <Form.Item label="姓名" name="name" rules={[{ required: true, message: '请输入姓名' }]}>
            <Input />
          </Form.Item>
          <Form.Item label="手机号" name="mobile" rules={[{ required: true, message: '请输入手机号' }]}>
            <Input />
          </Form.Item>
          <Form.Item label="角色" name="role" rules={[{ required: true, message: '请选择角色' }]}>
            <Select options={roleOptions} />
          </Form.Item>
          <Form.Item label="部门" name="department">
            <Select allowClear options={deptOptions} />
          </Form.Item>
          <Form.Item label="负责楼栋" name="buildings">
            <Input />
          </Form.Item>
          <Form.Item label="初始密码" name="password" rules={[{ required: true, message: '请输入初始密码' }]}>
            <Input.Password />
          </Form.Item>
          <Form.Item label="微信 OpenID（可选）" name="wechatOpenId">
            <Input />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title="编辑员工"
        open={editOpen}
        onCancel={() => setEditOpen(false)}
        onOk={() => editForm.submit()}
        destroyOnClose
      >
        <DetailActionBar
          targetId={editingStaff?.id}
          onEdit={() => {}}
          onFlow={() => {}}
          onExport={() => msgApi.info('员工导出请使用列表导出')}
          onViewLogs={() => editingStaff?.id && void openLogs(editingStaff.id)}
        />
        <Form
          form={editForm}
          layout="vertical"
          onFinish={async (values) => {
            if (!editingStaff) return;
            await updateStaff(editingStaff.id, values);
            msgApi.success('更新成功');
            setEditOpen(false);
            setEditingStaff(null);
            clearDraft();
            await loadData(page, pageSize);
          }}
        >
          <Form.Item label="姓名" name="name" rules={[{ required: true, message: '请输入姓名' }]}>
            <Input />
          </Form.Item>
          <Form.Item label="手机号" name="mobile" rules={[{ required: true, message: '请输入手机号' }]}>
            <Input />
          </Form.Item>
          <Form.Item label="角色" name="role" rules={[{ required: true, message: '请选择角色' }]}>
            <Select options={roleOptions} />
          </Form.Item>
          <Form.Item label="部门" name="department">
            <Select allowClear options={deptOptions} />
          </Form.Item>
          <Form.Item label="负责楼栋" name="buildings">
            <Input />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title="重置密码"
        open={resetPwdOpen}
        onCancel={() => setResetPwdOpen(false)}
        onOk={() => resetPwdForm.submit()}
        destroyOnClose
      >
        <Form
          form={resetPwdForm}
          layout="vertical"
          onFinish={async (values) => {
            if (!editingStaff) return;
            await resetPassword(editingStaff.id, values.newPassword);
            msgApi.success('密码重置成功');
            setResetPwdOpen(false);
            setEditingStaff(null);
            resetPwdForm.resetFields();
          }}
        >
          <Form.Item label="新密码" name="newPassword" rules={[{ required: true, message: '请输入新密码' }]}>
            <Input.Password />
          </Form.Item>
        </Form>
      </Modal>

      <Drawer title="员工操作日志" open={logOpen} onClose={() => setLogOpen(false)} width={620} destroyOnClose>
        {logs.length === 0 ? (
          <Empty description="暂无操作日志" />
        ) : (
          <Timeline
            items={logs.map((log) => {
              const typeInfo = OPERATION_TYPE_MAP[log.operationType] || {
                color: 'gray',
                label: log.operationType,
              };
              return {
                color: typeInfo.color,
                children: (
                  <div className="log-item">
                    <div className="log-item-header">
                      <Tag color={typeInfo.color}>{typeInfo.label}</Tag>
                      <Text type="secondary">{dayjs(log.createdAt).format('YYYY-MM-DD HH:mm:ss.SSS')}</Text>
                    </div>
                    <div className="log-item-content">
                      <Text>
                        <Text strong>{log.operatorName || '-'}</Text>
                        {log.operationDetail ? `：${log.operationDetail}` : ''}
                      </Text>
                    </div>
                    <Space direction="vertical" size={0}>
                      <Text type="secondary" style={{ fontSize: 12 }}>
                        IP: {log.ipAddress || '-'}
                      </Text>
                      <Text type="secondary" style={{ fontSize: 12 }}>
                        浏览器: {log.userAgent || '-'}
                      </Text>
                    </Space>
                  </div>
                ),
              };
            })}
          />
        )}
      </Drawer>
    </div>
  );
}
