import {
  Button,
  Card,
  Checkbox,
  Form,
  Input,
  Modal,
  Popconfirm,
  Progress,
  Radio,
  Select,
  Space,
  Table,
  Tag,
  Typography,
  Upload,
  message,
} from 'antd';
import type { ColumnsType } from 'antd/es/table';
import dayjs from 'dayjs';
import { useEffect, useMemo, useRef, useState } from 'react';
import type { UploadRequestOption } from 'rc-upload/lib/interface';
import Quill from 'quill';
import 'quill/dist/quill.snow.css';
import {
  cloneNotice,
  deleteNotice,
  getNoticeAdminDetail,
  getNoticeReaders,
  getNoticeStats,
  listNoticeHistory,
  publishDraftNotice,
  publishNotice,
  republishNotice,
  revokeNotice,
  uploadNoticeAttachment,
} from '../api/notices';
import { usePageDraft } from '../hooks/usePageDraft';
import type {
  NoticeAdminDetail,
  NoticeCreateRequest,
  NoticeHistoryItem,
  NoticeLevel,
  NoticeReader,
  NoticeStats,
  NoticeStatus,
} from '../api/types';
import type { AdminSession } from '../session';

interface NoticePublishPageProps {
  session: AdminSession | null;
}

interface NoticeFormValues {
  title: string;
  contentRich: string;
  level: 'NORMAL' | 'URGENT';
  noticeType: 'GENERAL' | 'SAFETY';
  pinned: boolean;
  effectiveStartAt: string;
  effectiveEndAt: string;
  targetScope: 'ALL' | 'BUILDING';
  targetValue?: string;
}

interface RepublishFormValues {
  effectiveStartAt: string;
  effectiveEndAt: string;
}

type PublishMode = 'DRAFT' | 'PUBLISHED' | 'SCHEDULED';

interface RichTextEditorProps {
  value?: string;
  onChange?: (value: string) => void;
  placeholder?: string;
}

const TOOLBAR: NonNullable<ConstructorParameters<typeof Quill>[1]>['modules'] = {
  toolbar: [
    [{ header: [1, 2, 3, false] }],
    ['bold', 'italic', 'underline', 'strike'],
    [{ list: 'ordered' }, { list: 'bullet' }],
    [{ color: [] }, { background: [] }],
    [{ align: [] }],
    ['link', 'blockquote', 'code-block'],
    ['clean'],
  ],
};

function toIsoDateTime(value: string): string {
  return new Date(value).toISOString();
}

function toInputDateTime(value: string): string {
  const date = new Date(value);
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(
    date.getMinutes(),
  )}`;
}

function formatDateTime(value?: string): string {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-';
}

function stripHtml(value: string): string {
  return value
    .replace(/<[^>]*>/g, '')
    .replace(/&nbsp;/g, ' ')
    .trim();
}

function statusTag(status: NoticeStatus) {
  if (status === 'PUBLISHED') return <Tag color="green">已发布</Tag>;
  if (status === 'REVOKED') return <Tag color="orange">已撤回</Tag>;
  if (status === 'EXPIRED') return <Tag>已过期</Tag>;
  return <Tag color="blue">草稿</Tag>;
}

function levelTag(level: NoticeLevel) {
  return level === 'URGENT' ? <Tag color="red">紧急</Tag> : <Tag color="blue">常规</Tag>;
}

function levelLabel(level?: NoticeLevel) {
  return level === 'URGENT' ? '紧急' : '常规';
}

function noticeTypeLabel(type?: NoticeFormValues['noticeType']) {
  return type === 'SAFETY' ? '安全告知' : '普通公告';
}

function targetTypeLabel(type: string) {
  if (type === 'ALL') return '全体业主';
  if (type === 'BUILDING') return '楼栋';
  if (type === 'UNIT') return '单元';
  return type;
}

function actionTypeLabel(type: string) {
  const map: Record<string, string> = {
    CREATE_DRAFT: '创建草稿',
    PUBLISH: '发布',
    PUBLISH_DRAFT: '发布草稿',
    REVOKE: '撤回',
    REPUBLISH: '重新发布',
    CLONE_SOURCE: '复制源公告',
    CLONE_DRAFT: '复制为草稿',
    CLONE_PUBLISHED: '复制并发布',
    DELETE: '删除',
    AUTO_PUBLISH: '定时自动发布',
  };
  return map[type] || type;
}

function RichTextEditor({ value, onChange, placeholder }: RichTextEditorProps) {
  const rootRef = useRef<HTMLDivElement | null>(null);
  const quillRef = useRef<Quill | null>(null);
  const normalizedValue = useMemo(() => value ?? '', [value]);

  useEffect(() => {
    if (!rootRef.current || quillRef.current) return;

    const quill = new Quill(rootRef.current, {
      theme: 'snow',
      placeholder,
      modules: TOOLBAR,
    });

    quill.on('text-change', () => {
      const html = quill.root.innerHTML;
      onChange?.(html === '<p><br></p>' ? '' : html);
    });

    quillRef.current = quill;
  }, [onChange, placeholder]);

  useEffect(() => {
    const quill = quillRef.current;
    if (!quill) return;
    const current = quill.root.innerHTML === '<p><br></p>' ? '' : quill.root.innerHTML;
    if (normalizedValue !== current) quill.root.innerHTML = normalizedValue || '';
  }, [normalizedValue]);

  return <div className="notice-editor" ref={rootRef} />;
}

export function NoticePublishPage({ session }: NoticePublishPageProps) {
  const [msgApi, contextHolder] = message.useMessage();

  const [form] = Form.useForm<NoticeFormValues>();
  const [republishForm] = Form.useForm<RepublishFormValues>();

  const [history, setHistory] = useState<NoticeHistoryItem[]>([]);
  const [loadingHistory, setLoadingHistory] = useState(false);
  const [actionId, setActionId] = useState<number | null>(null);

  const [statusFilter, setStatusFilter] = useState<'ALL' | NoticeStatus>('ALL');
  const [levelFilter, setLevelFilter] = useState<'ALL' | NoticeLevel>('ALL');
  const [keywordInput, setKeywordInput] = useState('');
  const [keywordApplied, setKeywordApplied] = useState('');

  const [editModalOpen, setEditModalOpen] = useState(false);
  const [publishMode, setPublishMode] = useState<PublishMode>('PUBLISHED');
  const [submitting, setSubmitting] = useState(false);

  const [detailOpen, setDetailOpen] = useState(false);
  const [detailLoading, setDetailLoading] = useState(false);
  const [detailData, setDetailData] = useState<NoticeAdminDetail | null>(null);
  const [detailStats, setDetailStats] = useState<NoticeStats>({ readCount: 0, ackCount: 0 });
  const [readerPage, setReaderPage] = useState(0);
  const [readerSize, setReaderSize] = useState(8);
  const [readerTotal, setReaderTotal] = useState(0);
  const [readers, setReaders] = useState<NoticeReader[]>([]);
  const [readerKeyword, setReaderKeyword] = useState('');
  const [readerReceiptType, setReaderReceiptType] = useState<'ALL' | 'READ' | 'ACK'>('ALL');

  const [republishOpen, setRepublishOpen] = useState(false);
  const [republishLoading, setRepublishLoading] = useState(false);
  const [republishTarget, setRepublishTarget] = useState<NoticeHistoryItem | null>(null);
  const { saveDraft, restoreDraft, clearDraft } = usePageDraft<Partial<NoticeFormValues>>({
    userId: session?.userId,
    pageKey: 'notice',
    formKey: 'publish-form',
  });
  const draftTimerRef = useRef<number | null>(null);

  const preview = Form.useWatch([], form) ?? {};

  const previewText = useMemo(() => {
    const scope = preview.targetScope === 'BUILDING' ? `楼栋：${preview.targetValue || '-'}` : '全区';
    return {
      title: preview.title || '公告标题预览',
      contentHtml: preview.contentRich || '<p>这里显示公告正文预览</p>',
      level: levelLabel(preview.level),
      noticeType: noticeTypeLabel(preview.noticeType),
      pinned: preview.pinned ? '是' : '否',
      scope,
    };
  }, [preview]);

  const refreshHistory = async () => {
    setLoadingHistory(true);
    try {
      const data = await listNoticeHistory({
        status: statusFilter === 'ALL' ? undefined : statusFilter,
        level: levelFilter === 'ALL' ? undefined : levelFilter,
        keyword: keywordApplied || undefined,
      });
      setHistory(data);
    } catch (error) {
      msgApi.error((error as Error).message);
    } finally {
      setLoadingHistory(false);
    }
  };

  useEffect(() => {
    void refreshHistory();
  }, [statusFilter, levelFilter, keywordApplied]);

  useEffect(() => {
    if (!editModalOpen) return;
    if (draftTimerRef.current) window.clearTimeout(draftTimerRef.current);
    draftTimerRef.current = window.setTimeout(() => {
      saveDraft(preview as Partial<NoticeFormValues>);
    }, 3000);
    return () => {
      if (draftTimerRef.current) window.clearTimeout(draftTimerRef.current);
    };
  }, [editModalOpen, preview, saveDraft]);

  const openCreateModal = () => {
    form.resetFields();
    form.setFieldsValue({
      level: 'NORMAL',
      noticeType: 'GENERAL',
      pinned: false,
      targetScope: 'ALL',
      contentRich: '',
    });
    const restored = restoreDraft();
    if (restored) {
      form.setFieldsValue(restored as NoticeFormValues);
      msgApi.info('已恢复上次未提交草稿');
    }
    setPublishMode('PUBLISHED');
    setEditModalOpen(true);
  };

  const submitCreate = async (values: NoticeFormValues) => {
    setSubmitting(true);
    try {
      if (publishMode === 'SCHEDULED' && new Date(values.effectiveStartAt).getTime() <= Date.now()) {
        throw new Error('定时发布时间必须晚于当前时间');
      }
      const finalStatus = publishMode === 'SCHEDULED' ? 'DRAFT' : publishMode;
      const payload: NoticeCreateRequest = {
        title: values.title,
        contentRich: values.contentRich,
        level: values.level,
        noticeType: values.noticeType,
        pinned: values.pinned,
        effectiveStartAt: toIsoDateTime(values.effectiveStartAt),
        effectiveEndAt: toIsoDateTime(values.effectiveEndAt),
        publisherId: session?.userId ?? 0,
        status: finalStatus,
        targets:
          values.targetScope === 'ALL'
            ? [{ targetType: 'ALL', targetValue: 'ALL' }]
            : [{ targetType: 'BUILDING', targetValue: values.targetValue || '' }],
      };
      await publishNotice(payload);
      msgApi.success(
        publishMode === 'DRAFT' ? '草稿保存成功' : publishMode === 'SCHEDULED' ? '定时发布已设置' : '公告发布成功',
      );
      clearDraft();
      setEditModalOpen(false);
      await refreshHistory();
    } catch (error) {
      msgApi.error((error as Error).message);
    } finally {
      setSubmitting(false);
    }
  };

  const handleRevoke = async (id: number) => {
    setActionId(id);
    try {
      await revokeNotice(id, session?.userId ?? 0);
      msgApi.success('公告已撤回');
      await refreshHistory();
    } catch (error) {
      msgApi.error((error as Error).message);
    } finally {
      setActionId(null);
    }
  };

  const handleDelete = async (id: number) => {
    setActionId(id);
    try {
      await deleteNotice(id, session?.userId ?? 0);
      msgApi.success('公告已删除');
      await refreshHistory();
    } catch (error) {
      msgApi.error((error as Error).message);
    } finally {
      setActionId(null);
    }
  };

  const handlePublishDraft = async (id: number) => {
    setActionId(id);
    try {
      await publishDraftNotice(id, session?.userId ?? 0);
      msgApi.success('草稿已发布');
      await refreshHistory();
    } catch (error) {
      msgApi.error((error as Error).message);
    } finally {
      setActionId(null);
    }
  };

  const handleClone = async (row: NoticeHistoryItem) => {
    setActionId(row.id);
    try {
      await cloneNotice(row.id, {
        operatorId: session?.userId ?? 0,
        publisherId: session?.userId ?? 0,
        status: 'DRAFT',
      });
      msgApi.success('已复制为草稿');
      setStatusFilter('DRAFT');
      await refreshHistory();
    } catch (error) {
      msgApi.error((error as Error).message);
    } finally {
      setActionId(null);
    }
  };

  const openDetail = async (id: number) => {
    setDetailOpen(true);
    setDetailLoading(true);
    try {
      const [data, stats] = await Promise.all([getNoticeAdminDetail(id), getNoticeStats(id)]);
      setDetailData(data);
      setDetailStats(stats);
      setReaderPage(0);
      const readersData = await getNoticeReaders(id, { page: 0, size: readerSize });
      setReaders(readersData.items || []);
      setReaderTotal(readersData.total || 0);
    } catch (error) {
      msgApi.error((error as Error).message);
    } finally {
      setDetailLoading(false);
    }
  };

  const loadReaders = async (noticeId: number, page: number, size: number) => {
    const data = await getNoticeReaders(noticeId, {
      page,
      size,
      keyword: readerKeyword || undefined,
      receiptType: readerReceiptType === 'ALL' ? undefined : readerReceiptType,
    });
    setReaders(data.items || []);
    setReaderTotal(data.total || 0);
    setReaderPage(page);
    setReaderSize(size);
  };

  const handleUploadNoticeAttachment = async (options: UploadRequestOption) => {
    if (!detailData?.notice?.id || !options.file) {
      options.onError?.(new Error('上传参数无效'));
      return;
    }
    try {
      const file = options.file as File;
      await uploadNoticeAttachment(detailData.notice.id, file, session?.userId);
      const latest = await getNoticeAdminDetail(detailData.notice.id);
      setDetailData(latest);
      options.onSuccess?.({}, new XMLHttpRequest());
      msgApi.success('附件上传成功');
    } catch (error) {
      const err = error as Error;
      options.onError?.(err);
      msgApi.error(err.message);
    }
  };

  const openRepublish = (row: NoticeHistoryItem) => {
    setRepublishTarget(row);
    republishForm.setFieldsValue({
      effectiveStartAt: toInputDateTime(row.effectiveStartAt),
      effectiveEndAt: toInputDateTime(row.effectiveEndAt),
    });
    setRepublishOpen(true);
  };

  const submitRepublish = async () => {
    if (!republishTarget) return;
    try {
      const values = await republishForm.validateFields();
      setRepublishLoading(true);
      await republishNotice(republishTarget.id, {
        operatorId: session?.userId ?? 0,
        effectiveStartAt: toIsoDateTime(values.effectiveStartAt),
        effectiveEndAt: toIsoDateTime(values.effectiveEndAt),
      });
      msgApi.success('公告已重新发布');
      setRepublishOpen(false);
      await refreshHistory();
    } catch (error) {
      if (error instanceof Error) msgApi.error(error.message);
    } finally {
      setRepublishLoading(false);
    }
  };

  const columns: ColumnsType<NoticeHistoryItem> = [
    { title: '标题', dataIndex: 'title', key: 'title', ellipsis: true },
    { title: '状态', dataIndex: 'status', key: 'status', width: 100, render: (status) => statusTag(status) },
    { title: '级别', dataIndex: 'level', key: 'level', width: 90, render: (level) => levelTag(level) },
    { title: '置顶', dataIndex: 'pinned', key: 'pinned', width: 80, render: (pinned: boolean) => (pinned ? '是' : '否') },
    { title: '发布时间', dataIndex: 'createdAt', key: 'createdAt', width: 180, render: (value: string) => formatDateTime(value) },
    {
      title: '操作',
      key: 'actions',
      width: 330,
      render: (_, row) => (
        <Space size={4} wrap>
          <Button type="link" onClick={() => void openDetail(row.id)}>
            详情
          </Button>
          <Button type="link" onClick={() => void handleClone(row)} loading={actionId === row.id}>
            复制为草稿
          </Button>
          {row.status === 'PUBLISHED' ? (
            <Popconfirm
              title="确认撤回该公告？"
              onConfirm={() => handleRevoke(row.id)}
              okButtonProps={{ loading: actionId === row.id }}
            >
              <Button type="link">撤回</Button>
            </Popconfirm>
          ) : null}
          {row.status === 'DRAFT' ? (
            <Button type="link" onClick={() => void handlePublishDraft(row.id)} loading={actionId === row.id}>
              发布草稿
            </Button>
          ) : null}
          {(row.status === 'REVOKED' || row.status === 'EXPIRED') && (
            <Button type="link" onClick={() => openRepublish(row)}>
              重新发布
            </Button>
          )}
          <Popconfirm
            title="删除后无法恢复，确认删除？"
            onConfirm={() => handleDelete(row.id)}
            okButtonProps={{ danger: true, loading: actionId === row.id }}
          >
            <Button type="link" danger>
              删除
            </Button>
          </Popconfirm>
        </Space>
      ),
    },
  ];

  return (
    <Space direction="vertical" style={{ width: '100%' }} size={16} className="page-stack admin-list-console notice-console">
      {contextHolder}
      <Card
        bordered={false}
        title="公告管理"
        className="notice-manage-card"
        extra={
          <Space>
            <Button onClick={() => void refreshHistory()} loading={loadingHistory}>
              刷新
            </Button>
            <Button type="primary" onClick={openCreateModal}>
              新增公告
            </Button>
          </Space>
        }
      >
        <Space wrap className="notice-toolbar">
          <Select
            style={{ width: 140 }}
            value={statusFilter}
            onChange={(value) => setStatusFilter(value as 'ALL' | NoticeStatus)}
            options={[
              { label: '全部状态', value: 'ALL' },
              { label: '草稿', value: 'DRAFT' },
              { label: '已发布', value: 'PUBLISHED' },
              { label: '已撤回', value: 'REVOKED' },
              { label: '已过期', value: 'EXPIRED' },
            ]}
          />
          <Select
            style={{ width: 130 }}
            value={levelFilter}
            onChange={(value) => setLevelFilter(value as 'ALL' | NoticeLevel)}
            options={[
              { label: '全部级别', value: 'ALL' },
              { label: '常规', value: 'NORMAL' },
              { label: '紧急', value: 'URGENT' },
            ]}
          />
          <Input.Search
            style={{ width: 260 }}
            placeholder="搜索标题或正文关键词"
            value={keywordInput}
            onChange={(e) => setKeywordInput(e.target.value)}
            onSearch={(value) => setKeywordApplied(value.trim())}
            enterButton
          />
          <Button
            onClick={() => {
              setKeywordInput('');
              setKeywordApplied('');
              setStatusFilter('ALL');
              setLevelFilter('ALL');
            }}
          >
            重置筛选
          </Button>
          <Button onClick={() => setStatusFilter('DRAFT')}>草稿箱</Button>
        </Space>
        <Table
          className="notice-history-table"
          style={{ marginTop: 14 }}
          rowKey="id"
          loading={loadingHistory}
          columns={columns}
          dataSource={history}
          pagination={{ pageSize: 8 }}
        />
      </Card>

      <Modal
        title="新增公告"
        open={editModalOpen}
        className="notice-compose-modal"
        width={1120}
        destroyOnHidden
        onCancel={() => {
          if (!submitting) setEditModalOpen(false);
        }}
        footer={[
          <Button key="cancel" onClick={() => setEditModalOpen(false)} disabled={submitting}>
            取消
          </Button>,
          <Button
            key="draft"
            onClick={() => {
              setPublishMode('DRAFT');
              form.submit();
            }}
            loading={submitting && publishMode === 'DRAFT'}
          >
            保存草稿
          </Button>,
          <Button
            key="scheduled"
            onClick={() => {
              setPublishMode('SCHEDULED');
              form.submit();
            }}
            loading={submitting && publishMode === 'SCHEDULED'}
          >
            定时发布
          </Button>,
          <Button
            key="publish"
            type="primary"
            onClick={() => {
              setPublishMode('PUBLISHED');
              form.submit();
            }}
            loading={submitting && publishMode === 'PUBLISHED'}
          >
            发布公告
          </Button>,
        ]}
      >
        <div className="notice-grid">
          <Card bordered={false} title="发布预览" className="notice-preview">
            <Space direction="vertical" size={12} style={{ width: '100%' }}>
              <Typography.Title level={5}>{previewText.title}</Typography.Title>
              <div className="notice-preview-html" dangerouslySetInnerHTML={{ __html: previewText.contentHtml }} />
              <Typography.Text type="secondary">级别：{previewText.level}</Typography.Text>
              <Typography.Text type="secondary">类型：{previewText.noticeType}</Typography.Text>
              <Typography.Text type="secondary">置顶：{previewText.pinned}</Typography.Text>
              <Typography.Text type="secondary">范围：{previewText.scope}</Typography.Text>
            </Space>
          </Card>

          <Card bordered={false} title="发布表单">
            <Form form={form} layout="vertical" onFinish={submitCreate}>
              <Form.Item label="标题" name="title" rules={[{ required: true, message: '请输入标题' }]}>
                <Input placeholder="例如：临时停水通知" />
              </Form.Item>
              <Form.Item
                label="内容"
                name="contentRich"
                rules={[
                  { required: true, message: '请输入内容' },
                  {
                    validator: (_, value) =>
                      stripHtml(value || '').length > 0 ? Promise.resolve() : Promise.reject(new Error('内容不能为空')),
                  },
                ]}
              >
                <RichTextEditor placeholder="请输入公告内容..." />
              </Form.Item>

              <Form.Item label="发布范围" name="targetScope">
                <Radio.Group options={[{ label: '全区', value: 'ALL' }, { label: '指定楼栋', value: 'BUILDING' }]} />
              </Form.Item>

              <Form.Item noStyle shouldUpdate>
                {() =>
                  form.getFieldValue('targetScope') === 'BUILDING' ? (
                    <Form.Item label="楼栋标识" name="targetValue" rules={[{ required: true, message: '请输入楼栋标识' }]}>
                      <Input placeholder="例如：1号楼" />
                    </Form.Item>
                  ) : null
                }
              </Form.Item>

              <Form.Item label="公告级别" name="level">
                <Radio.Group options={[{ label: '常规', value: 'NORMAL' }, { label: '紧急', value: 'URGENT' }]} />
              </Form.Item>

              <Form.Item label="公告类型" name="noticeType">
                <Radio.Group options={[{ label: '普通公告', value: 'GENERAL' }, { label: '安全告知', value: 'SAFETY' }]} />
              </Form.Item>

              <Form.Item label="发布方式">
                <Radio.Group
                  value={publishMode}
                  onChange={(e) => setPublishMode(e.target.value as PublishMode)}
                  options={[
                    { label: '立即发布', value: 'PUBLISHED' },
                    { label: '定时发布', value: 'SCHEDULED' },
                    { label: '仅保存草稿', value: 'DRAFT' },
                  ]}
                />
              </Form.Item>

              <Form.Item
                label="有效开始时间"
                name="effectiveStartAt"
                rules={[{ required: true, message: '请选择开始时间' }]}
              >
                <Input type="datetime-local" />
              </Form.Item>

              <Form.Item
                label="有效结束时间"
                name="effectiveEndAt"
                rules={[{ required: true, message: '请选择结束时间' }]}
              >
                <Input type="datetime-local" />
              </Form.Item>

              <Form.Item name="pinned" valuePropName="checked">
                <Checkbox>置顶公告</Checkbox>
              </Form.Item>
            </Form>
          </Card>
        </div>
      </Modal>

      <Modal
        title={republishTarget ? `重新发布：${republishTarget.title}` : '重新发布公告'}
        open={republishOpen}
        className="notice-republish-modal"
        onCancel={() => setRepublishOpen(false)}
        onOk={() => void submitRepublish()}
        okText="确认发布"
        cancelText="取消"
        confirmLoading={republishLoading}
      >
        <Form form={republishForm} layout="vertical">
          <Form.Item
            label="新的有效开始时间"
            name="effectiveStartAt"
            rules={[{ required: true, message: '请选择开始时间' }]}
          >
            <Input type="datetime-local" />
          </Form.Item>
          <Form.Item
            label="新的有效结束时间"
            name="effectiveEndAt"
            rules={[{ required: true, message: '请选择结束时间' }]}
          >
            <Input type="datetime-local" />
          </Form.Item>
        </Form>
      </Modal>

      <Modal title="公告详情" open={detailOpen} className="notice-detail-modal" onCancel={() => setDetailOpen(false)} footer={null} width={980}>
        {detailLoading || !detailData ? (
          <Typography.Text type="secondary">加载中...</Typography.Text>
        ) : (
          <Space direction="vertical" size={14} style={{ width: '100%' }}>
            <div className="notice-detail-head">
              <Typography.Title level={5} style={{ margin: 0 }}>
                {detailData.notice.title}
              </Typography.Title>
              <Space wrap>
                {statusTag(detailData.notice.status)}
                {levelTag(detailData.notice.level)}
                <Tag>{detailData.notice.noticeType === 'SAFETY' ? '安全告知' : '普通公告'}</Tag>
                <Tag>{detailData.notice.pinned ? '置顶公告' : '普通排序'}</Tag>
              </Space>
              <div className="notice-detail-meta-grid">
                <div className="notice-meta-item">
                  <Typography.Text type="secondary">有效开始</Typography.Text>
                  <Typography.Text>{formatDateTime(detailData.notice.effectiveStartAt)}</Typography.Text>
                </div>
                <div className="notice-meta-item">
                  <Typography.Text type="secondary">有效结束</Typography.Text>
                  <Typography.Text>{formatDateTime(detailData.notice.effectiveEndAt)}</Typography.Text>
                </div>
                <div className="notice-meta-item">
                  <Typography.Text type="secondary">发布人</Typography.Text>
                  <Typography.Text>ID: {detailData.notice.publisherId}</Typography.Text>
                </div>
                <div className="notice-meta-item">
                  <Typography.Text type="secondary">创建时间</Typography.Text>
                  <Typography.Text>{formatDateTime(detailData.notice.createdAt)}</Typography.Text>
                </div>
              </div>
            </div>

            <Card size="small" title="公告正文">
              <div dangerouslySetInnerHTML={{ __html: detailData.notice.contentRich }} />
            </Card>

            <Card size="small" title="目标范围">
              <Space wrap>
                {detailData.targets.map((t, idx) => (
                  <Tag key={`${t.targetType}-${t.targetValue}-${idx}`}>
                    {targetTypeLabel(t.targetType)}：{t.targetValue === 'ALL' ? '全部' : t.targetValue}
                  </Tag>
                ))}
              </Space>
            </Card>

            <Card size="small" title="阅读统计">
          <Space direction="vertical" style={{ width: '100%' }} className="notice-detail-stack">
                <Typography.Text>已读人数：{detailStats.readCount}</Typography.Text>
                <Typography.Text>确认人数：{detailStats.ackCount}</Typography.Text>
                <Progress
                  percent={
                    detailStats.readCount > 0
                      ? Math.min(100, Math.round((detailStats.ackCount / detailStats.readCount) * 100))
                      : 0
                  }
                  format={(v) => `确认率 ${v ?? 0}%`}
                />
              </Space>
            </Card>

            <Card
              size="small"
              title="公告附件"
              extra={
                <Upload
                  customRequest={handleUploadNoticeAttachment}
                  showUploadList={false}
                  accept="image/*,video/*,.pdf,.doc,.docx,.xls,.xlsx,.zip,.rar"
                >
                  <Button size="small">上传附件</Button>
                </Upload>
              }
            >
              <Space wrap>
                {(detailData.attachments || []).length ? (
                  detailData.attachments.map((item) => (
                    <Tag key={item.id}>
                      <a href={item.fileUrl} target="_blank" rel="noreferrer">
                        {item.fileName}
                      </a>
                    </Tag>
                  ))
                ) : (
                  <Typography.Text type="secondary">暂无附件</Typography.Text>
                )}
              </Space>
            </Card>

            <Card
              size="small"
              title="阅读明细"
              extra={
                <Space>
                  <Select
                    style={{ width: 120 }}
                    value={readerReceiptType}
                    options={[
                      { label: '全部类型', value: 'ALL' },
                      { label: '已读', value: 'READ' },
                      { label: '已确认', value: 'ACK' },
                    ]}
                    onChange={(v) => setReaderReceiptType(v)}
                  />
                  <Input
                    style={{ width: 180 }}
                    value={readerKeyword}
                    placeholder="姓名/手机号"
                    onChange={(e) => setReaderKeyword(e.target.value)}
                    onPressEnter={() => detailData.notice?.id && void loadReaders(detailData.notice.id, 0, readerSize)}
                  />
                  <Button onClick={() => detailData.notice?.id && void loadReaders(detailData.notice.id, 0, readerSize)}>
                    查询
                  </Button>
                </Space>
              }
            >
              <Table
                rowKey={(row) => `${row.userId}-${row.receiptType}-${row.ackAt ?? ''}`}
                size="small"
                dataSource={readers}
                pagination={{
                  current: readerPage + 1,
                  pageSize: readerSize,
                  total: readerTotal,
                  onChange: (page, size) => detailData.notice?.id && void loadReaders(detailData.notice.id, page - 1, size),
                }}
                columns={[
                  { title: '业主ID', dataIndex: 'userId', width: 90 },
                  { title: '姓名', dataIndex: 'userName', width: 120 },
                  { title: '手机号', dataIndex: 'mobile', width: 140 },
                  {
                    title: '类型',
                    dataIndex: 'receiptType',
                    width: 90,
                    render: (v: 'READ' | 'ACK') => (v === 'ACK' ? <Tag color="green">已确认</Tag> : <Tag>已读</Tag>),
                  },
                  { title: '时间', dataIndex: 'ackAt', render: (v: string) => formatDateTime(v) },
                ]}
              />
            </Card>

            <Card size="small" title="操作日志">
              <Table
                rowKey="id"
                size="small"
                pagination={false}
                dataSource={detailData.operationLogs}
                columns={[
                  { title: '时间', dataIndex: 'createdAt', width: 180, render: (value: string) => formatDateTime(value) },
                  { title: '操作', dataIndex: 'actionType', width: 160, render: (value: string) => actionTypeLabel(value) },
                  {
                    title: '操作人',
                    width: 180,
                    render: (_, row: { operatorId?: number; operatorName?: string }) =>
                      `${row.operatorName || '管理员'}${row.operatorId ? `（ID:${row.operatorId}）` : ''}`,
                  },
                  { title: '说明', dataIndex: 'detailText' },
                ]}
              />
            </Card>
          </Space>
        )}
      </Modal>
    </Space>
  );
}

