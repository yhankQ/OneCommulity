import {
  Avatar,
  Button,
  Card,
  Form,
  Input,
  Modal,
  Popconfirm,
  Select,
  Space,
  Table,
  Tag,
  Typography,
  message,
} from 'antd';
import dayjs from 'dayjs';
import { useEffect, useMemo, useRef, useState } from 'react';
import {
  createOwner,
  deleteOwner,
  exportOwners,
  getOwnerById,
  listOwners,
  updateOwner,
  updateOwnerTags,
} from '../api/owners';
import { DetailActionBar } from '../components/DetailActionBar';
import type { AdminOwnerItem, StaffStatus } from '../api/types';
import { usePageDraft } from '../hooks/usePageDraft';
import { readSession } from '../session';
import { exportRowsToExcel } from '../utils/excel';
import { friendlyTime } from '../utils/time';

const { Text } = Typography;
type OwnerStatus = StaffStatus | 'CANCELLED';

const STATUS_OPTIONS: { label: string; value: OwnerStatus | 'ALL' }[] = [
  { label: '全部状态', value: 'ALL' },
  { label: '启用', value: 'ENABLED' },
  { label: '禁用', value: 'DISABLED' },
  { label: '已注销', value: 'CANCELLED' },
];

export function OwnerManagementPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const [loading, setLoading] = useState(false);
  const [list, setList] = useState<AdminOwnerItem[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [status, setStatus] = useState<OwnerStatus | 'ALL'>('ALL');
  const [keyword, setKeyword] = useState('');
  const [onlyBlacklisted, setOnlyBlacklisted] = useState(false);
  const [onlyFavorite, setOnlyFavorite] = useState(false);
  const [editingOwner, setEditingOwner] = useState<AdminOwnerItem | null>(null);
  const [remarkInput, setRemarkInput] = useState('');
  const [remarkSaving, setRemarkSaving] = useState(false);

  const [ownerModalOpen, setOwnerModalOpen] = useState(false);
  const [ownerModalMode, setOwnerModalMode] = useState<'create' | 'edit'>('create');
  const [editingOwnerForm, setEditingOwnerForm] = useState<AdminOwnerItem | null>(null);
  const [ownerSaving, setOwnerSaving] = useState(false);
  const [ownerForm] = Form.useForm<{
    name: string;
    mobile: string;
    status: OwnerStatus;
    buildings?: string;
    password?: string;
  }>();
  const session = readSession();
  const draftTimerRef = useRef<number | null>(null);
  const { saveDraft, restoreDraft, clearDraft } = usePageDraft<Record<string, unknown>>({
    userId: session?.userId,
    pageKey: 'owner',
    formKey: 'owner-form',
  });

  const loadData = async () => {
    setLoading(true);
    try {
      const res = await listOwners({
        page: page - 1,
        size: pageSize,
        status: status === 'ALL' ? undefined : status,
        keyword: keyword || undefined,
        blacklisted: onlyBlacklisted ? true : undefined,
        favorite: onlyFavorite ? true : undefined,
      });
      setList(res.content || []);
      setTotal(res.totalElements || 0);
    } catch (error) {
      msgApi.error((error as Error).message || '加载业主列表失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadData();
  }, [page, pageSize, status, keyword, onlyBlacklisted, onlyFavorite]);

  useEffect(() => {
    if (!ownerModalOpen) return;
    if (draftTimerRef.current) window.clearTimeout(draftTimerRef.current);
    draftTimerRef.current = window.setTimeout(() => {
      saveDraft(ownerForm.getFieldsValue(true));
    }, 3000);
    return () => {
      if (draftTimerRef.current) window.clearTimeout(draftTimerRef.current);
    };
  }, [ownerModalOpen, ownerForm, saveDraft]);

  useEffect(() => {
    const handler = (event: Event) => {
      const custom = event as CustomEvent<{ pageKey?: string; targetId?: number }>;
      if (custom.detail?.pageKey !== 'owner' || !custom.detail?.targetId) return;
      void (async () => {
        try {
          const owner = await getOwnerById(custom.detail.targetId as number);
          openEditOwnerModal(owner);
        } catch {
          msgApi.warning('目标业主不存在或无法打开');
        }
      })();
    };
    window.addEventListener('oc-admin-open-target', handler as EventListener);
    return () => window.removeEventListener('oc-admin-open-target', handler as EventListener);
  }, []);

  const toggleOwnerFlag = async (
    owner: AdminOwnerItem,
    field: 'favorite' | 'blacklisted',
    nextValue: boolean,
  ) => {
    try {
      await updateOwnerTags(owner.id, { [field]: nextValue });
      msgApi.success(field === 'favorite' ? '收藏状态已更新' : '拉黑状态已更新');
      await loadData();
    } catch (error) {
      msgApi.error((error as Error).message);
    }
  };

  const openRemarkModal = (owner: AdminOwnerItem) => {
    setEditingOwner(owner);
    setRemarkInput(owner.adminRemark || '');
  };

  const saveRemark = async () => {
    if (!editingOwner) return;
    setRemarkSaving(true);
    try {
      await updateOwnerTags(editingOwner.id, { adminRemark: remarkInput.trim() });
      msgApi.success('备注已更新');
      setEditingOwner(null);
      setRemarkInput('');
      await loadData();
    } catch (error) {
      msgApi.error((error as Error).message);
    } finally {
      setRemarkSaving(false);
    }
  };

  const openCreateOwnerModal = () => {
    setOwnerModalMode('create');
    setEditingOwnerForm(null);
    ownerForm.setFieldsValue({ name: '', mobile: '', status: 'ENABLED', buildings: '', password: '' });
    const restored = restoreDraft();
    if (restored) ownerForm.setFieldsValue(restored as object);
    setOwnerModalOpen(true);
  };

  const openEditOwnerModal = (owner: AdminOwnerItem) => {
    setOwnerModalMode('edit');
    setEditingOwnerForm(owner);
    ownerForm.setFieldsValue({
      name: owner.name || '',
      mobile: owner.mobile || '',
      status: (owner.status as OwnerStatus) || 'ENABLED',
      buildings: owner.buildings || '',
      password: '',
    });
    const restored = restoreDraft();
    if (restored) ownerForm.setFieldsValue({ ...(restored as object), name: owner.name || '', mobile: owner.mobile || '' });
    setOwnerModalOpen(true);
  };

  const saveOwner = async () => {
    try {
      const values = await ownerForm.validateFields();
      setOwnerSaving(true);
      if (ownerModalMode === 'create') {
        await createOwner({
          name: values.name.trim(),
          mobile: values.mobile.trim(),
          password: String(values.password || '').trim(),
          status: values.status,
          buildings: values.buildings?.trim() || undefined,
        });
        msgApi.success('业主已创建');
      } else if (editingOwnerForm) {
        await updateOwner(editingOwnerForm.id, {
          name: values.name.trim(),
          mobile: values.mobile.trim(),
          status: values.status,
          buildings: values.buildings?.trim() || undefined,
          password: values.password?.trim() || undefined,
        });
        msgApi.success('业主信息已更新');
      }
      setOwnerModalOpen(false);
      setEditingOwnerForm(null);
      ownerForm.resetFields();
      clearDraft();
      await loadData();
    } catch (error) {
      if ((error as { errorFields?: unknown[] })?.errorFields) {
        return;
      }
      msgApi.error((error as Error).message || '保存失败');
    } finally {
      setOwnerSaving(false);
    }
  };

  const handleDeleteOwner = async (owner: AdminOwnerItem) => {
    try {
      await deleteOwner(owner.id);
      msgApi.success('业主已删除');
      await loadData();
    } catch (error) {
      msgApi.error((error as Error).message || '删除失败');
    }
  };

  const columns = useMemo(
    () => [
      {
        title: '业主',
        dataIndex: 'name',
        key: 'name',
        render: (name: string, row: AdminOwnerItem) => (
          <Space>
            <Avatar style={{ backgroundColor: '#456c3f' }}>{name?.charAt(0) || '?'}</Avatar>
            <div>
              <Text strong>{name || '-'}</Text>
              <br />
              <Text type="secondary" style={{ fontSize: 12 }}>
                UID: {row.uid || '-'}
              </Text>
            </div>
          </Space>
        ),
      },
      { title: '手机号', dataIndex: 'mobile', key: 'mobile', width: 140, render: (v?: string) => v || '-' },
      {
        title: '楼栋',
        dataIndex: 'buildings',
        key: 'buildings',
        width: 170,
        render: (v?: string) => v || '-',
      },
      {
        title: '状态',
        dataIndex: 'status',
        key: 'status',
        width: 100,
        render: (value: OwnerStatus) =>
          value === 'ENABLED'
            ? <Tag color="success">启用</Tag>
            : value === 'CANCELLED'
              ? <Tag>已注销</Tag>
              : <Tag color="error">禁用</Tag>,
      },
      {
        title: '标签',
        key: 'tags',
        width: 220,
        render: (_: unknown, row: AdminOwnerItem) => (
          <Space wrap size={6}>
            {row.wechatBound ? <Tag color="processing">微信已绑定</Tag> : <Tag>未绑定微信</Tag>}
            {row.favorite ? <Tag color="gold">已收藏</Tag> : null}
            {row.blacklisted ? <Tag color="volcano">黑名单</Tag> : null}
          </Space>
        ),
      },
      {
        title: '最后登录',
        dataIndex: 'lastLoginAt',
        key: 'lastLoginAt',
        width: 120,
        render: (v?: string) => friendlyTime(v),
      },
      {
        title: '备注',
        dataIndex: 'adminRemark',
        key: 'adminRemark',
        render: (value?: string) => value || <Text type="secondary">-</Text>,
      },
      {
        title: '操作',
        key: 'action',
        width: 380,
        render: (_: unknown, row: AdminOwnerItem) => (
          <Space size={4} wrap>
            <Button type="text" size="small" onClick={() => void toggleOwnerFlag(row, 'favorite', !row.favorite)}>
              {row.favorite ? '取消收藏' : '收藏'}
            </Button>
            <Button
              type="text"
              size="small"
              danger={!row.blacklisted}
              onClick={() => void toggleOwnerFlag(row, 'blacklisted', !row.blacklisted)}
            >
              {row.blacklisted ? '解除拉黑' : '拉黑'}
            </Button>
            <Button type="text" size="small" onClick={() => openRemarkModal(row)}>
              备注
            </Button>
            <Button type="text" size="small" onClick={() => openEditOwnerModal(row)}>
              编辑
            </Button>
            <Popconfirm
              title="确认删除该业主？"
              description="删除后该业主将无法登录后台和小程序。"
              okText="删除"
              cancelText="取消"
              onConfirm={() => void handleDeleteOwner(row)}
            >
              <Button type="text" size="small" danger>
                删除
              </Button>
            </Popconfirm>
          </Space>
        ),
      },
    ],
    [],
  );

  return (
    <div className="page-stack">
      {contextHolder}

      <Card variant="borderless" className="staff-filter-card">
        <div className="staff-filters">
          <Input.Search
            placeholder="搜索姓名/手机号/UID"
            allowClear
            style={{ width: 260 }}
            onSearch={(value) => {
              setKeyword(value.trim());
              setPage(1);
            }}
          />
          <Select
            style={{ width: 140 }}
            options={STATUS_OPTIONS}
            value={status}
            onChange={(value) => {
              setStatus(value as OwnerStatus | 'ALL');
              setPage(1);
            }}
          />
          <Button
            type={onlyFavorite ? 'primary' : 'default'}
            onClick={() => {
              setOnlyFavorite(!onlyFavorite);
              setPage(1);
            }}
          >
            仅收藏
          </Button>
          <Button
            danger={onlyBlacklisted}
            onClick={() => {
              setOnlyBlacklisted(!onlyBlacklisted);
              setPage(1);
            }}
          >
            仅黑名单
          </Button>
          <Space className="staff-filter-actions">
            <Button type="primary" onClick={openCreateOwnerModal}>
              新增业主
            </Button>
            <Button onClick={() => void loadData()} loading={loading}>
              刷新
            </Button>
            <Button
              onClick={async () => {
                try {
                  const rows = await exportOwners({
                    status: status === 'ALL' ? undefined : status,
                    keyword: keyword || undefined,
                    blacklisted: onlyBlacklisted ? true : undefined,
                    favorite: onlyFavorite ? true : undefined,
                  });
                  exportRowsToExcel(
                    `业主列表_${dayjs().format('YYYY-MM-DD')}`,
                    ['UID', '姓名', '手机号', '楼栋', '状态', '微信绑定', '收藏', '黑名单', '备注', '最后登录', '创建时间'],
                    (rows || []).map((item) => [
                      item.uid || '-',
                      item.name || '-',
                      item.mobile || '-',
                      item.buildings || '-',
                      item.status === 'ENABLED' ? '启用' : '禁用',
                      item.wechatBound ? '是' : '否',
                      item.favorite ? '是' : '否',
                      item.blacklisted ? '是' : '否',
                      item.adminRemark || '-',
                      item.lastLoginAt ? dayjs(item.lastLoginAt).format('YYYY-MM-DD HH:mm:ss') : '-',
                      item.createdAt ? dayjs(item.createdAt).format('YYYY-MM-DD HH:mm:ss') : '-',
                    ]),
                  );
                  msgApi.success('导出成功');
                } catch (error) {
                  msgApi.error((error as Error).message || '导出失败');
                }
              }}
            >
              导出 Excel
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
            pageSize,
            total,
            showSizeChanger: true,
            showQuickJumper: true,
            showTotal: (v) => `共 ${v} 条`,
            onChange: (nextPage, nextSize) => {
              setPage(nextPage);
              setPageSize(nextSize);
            },
          }}
        />
      </Card>

      <Modal
        title={editingOwner ? `编辑备注：${editingOwner.name}` : '编辑备注'}
        open={!!editingOwner}
        onCancel={() => {
          if (!remarkSaving) {
            setEditingOwner(null);
            setRemarkInput('');
          }
        }}
        onOk={() => void saveRemark()}
        okText="保存"
        confirmLoading={remarkSaving}
      >
        <Input.TextArea
          rows={4}
          maxLength={256}
          showCount
          value={remarkInput}
          onChange={(e) => setRemarkInput(e.target.value)}
          placeholder="输入管理员备注..."
        />
      </Modal>

      <Modal
        title={ownerModalMode === 'create' ? '新增业主' : `编辑业主：${editingOwnerForm?.name || ''}`}
        open={ownerModalOpen}
        onCancel={() => {
          if (!ownerSaving) {
            setOwnerModalOpen(false);
            setEditingOwnerForm(null);
            ownerForm.resetFields();
          }
        }}
        onOk={() => void saveOwner()}
        okText="保存"
        cancelText="取消"
        confirmLoading={ownerSaving}
      >
        {ownerModalMode === 'edit' ? (
          <DetailActionBar
            targetId={editingOwnerForm?.id}
            onEdit={() => {}}
            onFlow={() => {}}
            onExport={() => msgApi.info('业主导出请使用列表导出')}
            onViewLogs={() => msgApi.info('业主标签与状态变更可在列表查看')}
          />
        ) : null}
        <Form form={ownerForm} layout="vertical" initialValues={{ status: 'ENABLED' }}>
          <Form.Item label="姓名" name="name" rules={[{ required: true, message: '请输入姓名' }]}>
            <Input maxLength={64} />
          </Form.Item>
          <Form.Item
            label="手机号"
            name="mobile"
            rules={[
              { required: true, message: '请输入手机号' },
              { pattern: /^1\d{10}$/, message: '手机号格式不正确' },
            ]}
          >
            <Input maxLength={11} />
          </Form.Item>
          <Form.Item label="状态" name="status">
            <Select
              options={[
                { label: '启用', value: 'ENABLED' },
                { label: '禁用', value: 'DISABLED' },
              ]}
            />
          </Form.Item>
          <Form.Item label="楼栋信息" name="buildings">
            <Input maxLength={256} placeholder="例如：3栋-2单元-1802" />
          </Form.Item>
          <Form.Item
            label={ownerModalMode === 'create' ? '登录密码' : '重置密码（可选）'}
            name="password"
            rules={ownerModalMode === 'create' ? [{ required: true, message: '请输入密码' }] : []}
          >
            <Input.Password maxLength={64} />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
