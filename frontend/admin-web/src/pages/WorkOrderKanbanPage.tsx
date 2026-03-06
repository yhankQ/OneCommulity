import {
  Alert,
  Badge,
  Button,
  Card,
  Checkbox,
  Col,
  DatePicker,
  Descriptions,
  Drawer,
  Empty,
  Form,
  Input,
  InputNumber,
  List,
  Modal,
  Row,
  Select,
  Space,
  Statistic,
  Tag,
  Timeline,
  Typography,
  Upload,
  message,
} from 'antd';
import dayjs, { Dayjs } from 'dayjs';
import { useEffect, useMemo, useState } from 'react';
import ReactMarkdown from 'react-markdown';
import type { UploadRequestOption } from 'rc-upload/lib/interface';
import remarkGfm from 'remark-gfm';
import { aiChat, listAiSummaryRecords, saveAiSummaryRecord } from '../api/ai';
import { createImSession, getImMessages, getImUnreadCount, sendImMessage } from '../api/im';
import { listStaff } from '../api/staff';
import {
  addProcessLog,
  assignWorkOrder,
  batchAssignWorkOrder,
  claimWorkOrder,
  completeWorkOrder,
  getWorkOrder,
  getWorkOrderAttachments,
  getWorkOrderDashboardSummary,
  getWorkOrderKanban,
  getWorkOrderTimeline,
  uploadWorkOrderAttachment,
} from '../api/workOrder';
import type { ImMessage, WorkOrder, WorkOrderCategory, WorkOrderStatus, WorkOrderTimelineItem } from '../api/types';
import { readSession } from '../session';
import { DetailActionBar } from '../components/DetailActionBar';
import { buildWorkOrderKanbanAiSummaryPrompt, sanitizeAiSummaryContent } from '../utils/aiSummary';

const { Text, Title } = Typography;
const { RangePicker } = DatePicker;

const CATEGORY_OPTIONS: { label: string; value: WorkOrderCategory }[] = [
  { label: '报修', value: 'REPAIR' },
  { label: '投诉', value: 'COMPLAINT' },
  { label: '咨询', value: 'CONSULT' },
  { label: '其他', value: 'OTHER' },
];

const STATUS_OPTIONS: { label: string; value: WorkOrderStatus; color: string }[] = [
  { label: '待处理', value: 'PENDING', color: 'orange' },
  { label: '已指派', value: 'ASSIGNED', color: 'blue' },
  { label: '处理中', value: 'IN_PROGRESS', color: 'cyan' },
  { label: '已完成', value: 'COMPLETED', color: 'green' },
  { label: '已关闭', value: 'CLOSED', color: 'default' },
];

const CATEGORY_MAP: Record<WorkOrderCategory, string> = {
  REPAIR: '报修',
  COMPLAINT: '投诉',
  CONSULT: '咨询',
  OTHER: '其他',
};

const IMAGE_EXT = ['.png', '.jpg', '.jpeg', '.gif', '.webp', '.bmp'];

function isImageUrl(url: string) {
  const lower = (url || '').toLowerCase();
  return IMAGE_EXT.some((ext) => lower.includes(ext));
}

function parseAttachmentId(url: string) {
  const match = String(url || '').match(/\/attachments\/(\d+)\/content/i);
  return match ? Number(match[1]) : 0;
}

function isImageAttachment(item: { fileName?: string; contentType?: string; url?: string }) {
  const contentType = String(item.contentType || '').toLowerCase();
  if (contentType.startsWith('image/')) return true;
  return isImageUrl(item.url || '') || isImageUrl(item.fileName || '');
}

function isImageProcessMedia(
  url: string,
  attachments: Array<{ attachmentId: number; fileName: string; contentType?: string; url: string }>,
) {
  if (isImageUrl(url)) return true;
  const attachmentId = parseAttachmentId(url);
  if (!attachmentId) return false;
  const matched = attachments.find((item) => Number(item.attachmentId) === attachmentId);
  if (!matched) return /\/work-orders\/attachments\/\d+\/content/i.test(String(url || ''));
  return isImageAttachment(matched);
}

function parseImFileContent(content: string) {
  if (!content.includes('|')) return { name: '附件', url: content };
  const [name, url] = content.split('|');
  return { name: name || '附件', url: url || '' };
}

function parseMediaUrls(text?: string) {
  return String(text || '')
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean);
}

function appendImRequesterId(url: string, requesterId: number) {
  const raw = String(url || '').trim();
  if (!raw) return '';
  if (requesterId <= 0) return raw;
  if (!/\/work-orders\/attachments\/\d+\/content/i.test(raw)) return raw;
  if (/[?&]requesterId=/.test(raw)) return raw;
  return `${raw}${raw.includes('?') ? '&' : '?'}requesterId=${requesterId}`;
}

function formatDateTime(v?: string) {
  return v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-';
}

function isOverdueOrder(order: WorkOrder) {
  if (order.status === 'COMPLETED' || order.status === 'CLOSED') return false;
  return dayjs().diff(dayjs(order.createdAt), 'hour') >= 24;
}

export function WorkOrderKanbanPage() {
  const session = readSession();
  const operatorId = session?.userId || 0;
  const [msgApi, contextHolder] = message.useMessage();

  const [loading, setLoading] = useState(false);
  const [summary, setSummary] = useState({ pendingCount: 0, inProgressCount: 0, overdueCount: 0, todayClosedCount: 0 });
  const [kanbanData, setKanbanData] = useState<{ pending: WorkOrder[]; inProgress: WorkOrder[]; resolved: WorkOrder[] }>({ pending: [], inProgress: [], resolved: [] });
  const [aiSummaryLoading, setAiSummaryLoading] = useState(false);
  const [aiSummary, setAiSummary] = useState('');
  const [aiSummaryModalOpen, setAiSummaryModalOpen] = useState(false);

  const [category, setCategory] = useState<WorkOrderCategory | undefined>(undefined);
  const [range, setRange] = useState<[Dayjs, Dayjs] | null>(null);
  const [minStar, setMinStar] = useState<number | undefined>(undefined);
  const [maxStar, setMaxStar] = useState<number | undefined>(undefined);
  const [buildingKeyword, setBuildingKeyword] = useState('');

  const [selectedOrder, setSelectedOrder] = useState<WorkOrder | null>(null);
  const [timeline, setTimeline] = useState<WorkOrderTimelineItem[]>([]);
  const [attachments, setAttachments] = useState<Array<{ attachmentId: number; fileName: string; contentType?: string; url: string }>>([]);
  const [detailDrawerOpen, setDetailDrawerOpen] = useState(false);

  const [processModalOpen, setProcessModalOpen] = useState(false);
  const [assignModalOpen, setAssignModalOpen] = useState(false);
  const [batchAssignModalOpen, setBatchAssignModalOpen] = useState(false);
  const [selectedIds, setSelectedIds] = useState<number[]>([]);

  const [imSessionId, setImSessionId] = useState<number | null>(null);
  const [imMessages, setImMessages] = useState<ImMessage[]>([]);
  const [imInput, setImInput] = useState('');
  const [imUnread, setImUnread] = useState(0);

  const [assigneeOptions, setAssigneeOptions] = useState<Array<{ label: string; value: number }>>([]);

  const [processForm] = Form.useForm();
  const [assignForm] = Form.useForm();
  const [batchAssignForm] = Form.useForm();

  const loadSummary = async () => {
    try {
      setSummary(await getWorkOrderDashboardSummary());
    } catch {
      msgApi.error('加载工单统计失败');
    }
  };

  const loadKanban = async () => {
    setLoading(true);
    try {
      const data = await getWorkOrderKanban({
        category,
        from: range?.[0]?.startOf('day').toISOString(),
        to: range?.[1]?.endOf('day').toISOString(),
        minStar,
        maxStar,
      });
      setKanbanData({
        pending: data.pending || [],
        inProgress: data.inProgress || [],
        resolved: data.resolved || [],
      });
      setSelectedIds([]);
    } catch {
      msgApi.error('加载看板失败');
    } finally {
      setLoading(false);
    }
  };

  const loadLatestAiSummary = async () => {
    try {
      const result = await listAiSummaryRecords({ moduleCode: 'WORKORDER_KANBAN', page: 1, size: 1 });
      const latest = result.records?.[0];
      if (latest?.content) setAiSummary(sanitizeAiSummaryContent(latest.content));
    } catch {
      // Ignore history load failure
    }
  };

  useEffect(() => {
    void loadSummary();
    void loadKanban();
  }, [category, range, minStar, maxStar]);

  useEffect(() => {
    void loadLatestAiSummary();
  }, []);

  useEffect(() => {
    const loadAssignees = async () => {
      try {
        const data = await listStaff({ page: 0, size: 500, status: 'ENABLED', role: 'STAFF' });
        setAssigneeOptions((data.content || []).map((item) => ({ label: item.mobile ? `${item.name} (${item.mobile})` : item.name, value: item.id })));
      } catch {
        setAssigneeOptions([]);
      }
    };
    void loadAssignees();
  }, []);

  const refreshImState = async (sessionId: number) => {
    const [msgs, unreadData] = await Promise.all([getImMessages(sessionId), getImUnreadCount(sessionId, operatorId)]);
    setImMessages(msgs || []);
    setImUnread(unreadData.unreadCount || 0);
  };

  const loadDetail = async (order: WorkOrder) => {
    setSelectedOrder(order);
    setDetailDrawerOpen(true);
    try {
      const [detail, timelineData] = await Promise.all([
        getWorkOrder(order.id),
        getWorkOrderTimeline(order.id),
      ]);
      const attachmentRequesterId = Number(detail?.ownerId || order.ownerId || detail?.acceptedBy || order.acceptedBy || operatorId || 0);
      let atts: Array<{ attachmentId: number; fileName: string; contentType?: string; url: string }> = [];
      if (attachmentRequesterId > 0) {
        try {
          atts = await getWorkOrderAttachments(order.id, attachmentRequesterId);
        } catch {
          atts = [];
        }
      }
      setSelectedOrder(detail);
      setTimeline(timelineData || []);
      setAttachments((atts || []).map((item) => ({
        attachmentId: item.attachmentId,
        fileName: item.fileName,
        contentType: item.contentType,
        url: item.url,
      })));

      const imSession = await createImSession(order.id);
      setImSessionId(imSession.id);
      await refreshImState(imSession.id);
    } catch {
      setTimeline([]);
      setAttachments([]);
      msgApi.error('加载工单详情失败');
    }
  };

  useEffect(() => {
    if (!detailDrawerOpen || !imSessionId) return;
    const timer = window.setInterval(() => {
      void refreshImState(imSessionId);
    }, 10000);
    return () => window.clearInterval(timer);
  }, [detailDrawerOpen, imSessionId]);

  useEffect(() => {
    const handler = (event: Event) => {
      const custom = event as CustomEvent<{ pageKey?: string; targetId?: number }>;
      if (custom.detail?.pageKey !== 'workorder' || !custom.detail?.targetId) return;
      void (async () => {
        try {
          const detail = await getWorkOrder(custom.detail.targetId as number);
          if (detail?.id) {
            await loadDetail(detail);
          }
        } catch {
          msgApi.warning('目标工单不存在或无法打开');
        }
      })();
    };
    window.addEventListener('oc-admin-open-target', handler as EventListener);
    return () => window.removeEventListener('oc-admin-open-target', handler as EventListener);
  }, []);

  const handleClaim = async (order: WorkOrder) => {
    try {
      await claimWorkOrder(order.id, { operatorId });
      msgApi.success('接单成功');
      void loadSummary();
      void loadKanban();
    } catch {
      msgApi.error('接单失败');
    }
  };

  const handleAssign = async () => {
    if (!selectedOrder) return;
    try {
      const values = await assignForm.validateFields();
      await assignWorkOrder(selectedOrder.id, { operatorId, ...values });
      msgApi.success('指派成功');
      setAssignModalOpen(false);
      assignForm.resetFields();
      void loadSummary();
      void loadKanban();
      setDetailDrawerOpen(false);
    } catch {
      msgApi.error('指派失败');
    }
  };

  const handleBatchAssign = async () => {
    if (!selectedIds.length) return;
    try {
      const values = await batchAssignForm.validateFields();
      await batchAssignWorkOrder({ workOrderIds: selectedIds, operatorId, assigneeId: values.assigneeId, remark: values.remark });
      msgApi.success(`批量指派成功，共 ${selectedIds.length} 条`);
      setBatchAssignModalOpen(false);
      batchAssignForm.resetFields();
      setSelectedIds([]);
      void loadSummary();
      void loadKanban();
    } catch {
      msgApi.error('批量指派失败');
    }
  };

  const handleProcess = async () => {
    if (!selectedOrder) return;
    try {
      const values = await processForm.validateFields();
      await addProcessLog(selectedOrder.id, { operatorId, actionType: 'PROCESS', contentText: values.contentText });
      msgApi.success('处理记录已添加');
      setProcessModalOpen(false);
      processForm.resetFields();
      setTimeline(await getWorkOrderTimeline(selectedOrder.id));
    } catch {
      msgApi.error('添加处理记录失败');
    }
  };

  const handleComplete = async () => {
    if (!selectedOrder) return;
    try {
      await completeWorkOrder(selectedOrder.id, { operatorId });
      msgApi.success('工单已完成');
      setDetailDrawerOpen(false);
      void loadSummary();
      void loadKanban();
    } catch {
      msgApi.error('操作失败');
    }
  };

  const sendImText = async () => {
    if (!imSessionId || !imInput.trim()) return;
    if (!selectedOrder || selectedOrder.status === 'COMPLETED' || selectedOrder.status === 'CLOSED') {
      msgApi.warning('工单已完工或关闭，不能继续在线沟通');
      return;
    }
    await sendImMessage(imSessionId, { senderId: operatorId, msgType: 'TEXT', content: imInput.trim() });
    setImInput('');
    await refreshImState(imSessionId);
  };

  const sendImFile = async (options: UploadRequestOption, msgType: 'IMAGE' | 'FILE') => {
    if (!imSessionId || !options.file) return;
    if (!selectedOrder || selectedOrder.status === 'COMPLETED' || selectedOrder.status === 'CLOSED') {
      msgApi.warning('工单已完工或关闭，不能继续在线沟通');
      options.onError?.(new Error('work order in final status'));
      return;
    }
    const file = options.file as File;
    try {
      const upload = await uploadWorkOrderAttachment(file, operatorId);
      const fileUrl = upload?.url || '';
      if (!fileUrl) throw new Error('上传失败，未返回文件地址');
      const content = `${file.name}|${fileUrl}`;
      await sendImMessage(imSessionId, { senderId: operatorId, msgType, content });
      await refreshImState(imSessionId);
      options.onSuccess?.({}, new XMLHttpRequest());
    } catch (error) {
      options.onError?.(error as Error);
    }
  };

  const statusLabel = useMemo(() => (selectedOrder ? STATUS_OPTIONS.find((x) => x.value === selectedOrder.status) : null), [selectedOrder]);
  const imReadOnly = !selectedOrder || selectedOrder.status === 'COMPLETED' || selectedOrder.status === 'CLOSED';
  const totalCount = kanbanData.pending.length + kanbanData.inProgress.length + kanbanData.resolved.length;
  const overdueInBoard = useMemo(
    () => [...kanbanData.pending, ...kanbanData.inProgress, ...kanbanData.resolved].filter((x) => isOverdueOrder(x)).length,
    [kanbanData],
  );
  const pendingRatio = totalCount > 0 ? (kanbanData.pending.length / totalCount) * 100 : 0;
  const inProgressRatio = totalCount > 0 ? (kanbanData.inProgress.length / totalCount) * 100 : 0;
  const resolvedRatio = totalCount > 0 ? (kanbanData.resolved.length / totalCount) * 100 : 0;
  const selectedOrderLabels = useMemo(() => {
    const allOrders = [...kanbanData.pending, ...kanbanData.inProgress, ...kanbanData.resolved];
    const orderMap = new Map(allOrders.map((item) => [item.id, item]));
    return selectedIds.map((id) => {
      const order = orderMap.get(id);
      const name = order?.contentText?.trim() || '未命名工单';
      const code = order?.code || `#${id}`;
      return `${code} - ${name}`;
    });
  }, [kanbanData, selectedIds]);
  const initialWorkOrderMedia = useMemo(() => {
    const startLog = timeline.find((item) => String(item.actionType || '').toUpperCase() === 'ACCEPT');
    const urls = parseMediaUrls(startLog?.mediaUrls || '');
    return urls.map((url, idx) => {
      const attachmentId = parseAttachmentId(url);
      const matched = attachments.find((x) => Number(x.attachmentId) === attachmentId);
      const isImage = isImageProcessMedia(url, attachments);
      return {
        url,
        isImage,
        name: matched?.fileName || `附件${idx + 1}`,
      };
    });
  }, [timeline, attachments]);

  const generateAiSummary = async () => {
    setAiSummaryLoading(true);
    try {
      const prompt = buildWorkOrderKanbanAiSummaryPrompt({
        rangeText: range ? `${range[0].format('YYYY-MM-DD HH:mm:ss')} ~ ${range[1].format('YYYY-MM-DD HH:mm:ss')}` : '未筛选时间范围',
        category,
        minStar,
        maxStar,
        keyword: buildingKeyword,
        summary,
        board: kanbanData,
        ratios: { pendingRatio, inProgressRatio, resolvedRatio },
        overdueInBoard,
      });
      const result = await aiChat({
        prompt,
        temperature: 0.2,
        maxTokens: 1400,
      });
      const content = sanitizeAiSummaryContent(result.content || '');
      setAiSummary(content);
      setAiSummaryModalOpen(true);
      await saveAiSummaryRecord({
        moduleCode: 'WORKORDER_KANBAN',
        moduleName: '工单看板',
        providerCode: result.providerCode,
        modelName: result.modelName,
        prompt,
        content,
        filtersJson: JSON.stringify({ category, minStar, maxStar, keyword: buildingKeyword, hasRange: !!range }),
      });
      msgApi.success(`AI总结已生成并保存（${result.providerCode} / ${result.modelName}）`);
    } catch (error) {
      msgApi.error((error as Error).message || 'AI总结生成失败');
    } finally {
      setAiSummaryLoading(false);
    }
  };

  const itemToneClass = (status: WorkOrderStatus) => {
    if (status === 'PENDING') return 'tone-pending';
    if (status === 'ASSIGNED') return 'tone-assigned';
    if (status === 'IN_PROGRESS') return 'tone-progress';
    if (status === 'COMPLETED') return 'tone-completed';
    return 'tone-closed';
  };

  const renderColumn = (title: string, rows: WorkOrder[], emptyText: string, color: string) => {
    const keyword = buildingKeyword.trim().toLowerCase();
    const filtered = rows.filter((row) => {
      if (!keyword) return true;
      return `${row.houseId || ''} ${row.locationText || ''} ${row.contentText || ''}`.toLowerCase().includes(keyword);
    });
    const overdueCount = filtered.filter((x) => isOverdueOrder(x)).length;
    const share = totalCount > 0 ? Math.round((filtered.length / totalCount) * 100) : 0;

    return (
      <div className="kanban-column">
        <div className="kanban-column-header">
          <Space direction="vertical" size={4} style={{ width: '100%' }}>
            <Text strong>{title}</Text>
            <div className="kanban-column-progress">
              <div className="kanban-column-progress-fill" style={{ width: `${share}%`, backgroundColor: color }} />
            </div>
            <div className="kanban-column-meta">
              <Text type="secondary" style={{ fontSize: 12 }}>占比 {share}%</Text>
              <Text type="secondary" style={{ fontSize: 12 }}>逾期 {overdueCount}</Text>
            </div>
          </Space>
          <Badge count={filtered.length} style={{ backgroundColor: color }} />
        </div>
        <div className="kanban-column-content">
          {filtered.length === 0 ? <Empty description={emptyText} image={Empty.PRESENTED_IMAGE_SIMPLE} /> : (
            <List
              loading={loading}
              dataSource={filtered}
              renderItem={(order) => (
                <List.Item className={`kanban-item ${itemToneClass(order.status)} ${isOverdueOrder(order) ? 'is-overdue' : ''}`} onClick={() => void loadDetail(order)}>
                  <div className="kanban-item-content">
                    <div className="kanban-item-header">
                      <Space>
                        {order.status === 'PENDING' ? <Checkbox checked={selectedIds.includes(order.id)} onClick={(e) => e.stopPropagation()} onChange={(e) => setSelectedIds((prev) => e.target.checked ? Array.from(new Set([...prev, order.id])) : prev.filter((id) => id !== order.id))} /> : null}
                        <Text strong>{order.code}</Text>
                      </Space>
                      <Space size={6}>
                        {isOverdueOrder(order) ? <Tag color="error">逾期</Tag> : null}
                        <Tag color={order.category === 'COMPLAINT' ? 'red' : 'blue'}>{CATEGORY_MAP[order.category]}</Tag>
                      </Space>
                    </div>
                    <Text type="secondary" ellipsis>{order.contentText}</Text>
                    <Space size={6}>
                      <Tag bordered={false}>{STATUS_OPTIONS.find((x) => x.value === order.status)?.label || order.status}</Tag>
                      {(order.status === 'COMPLETED' || order.status === 'CLOSED')
                        ? (order.evaluationSummary?.star
                          ? <Tag bordered={false} color="gold">评分 {order.evaluationSummary.star}</Tag>
                          : <Tag bordered={false}>未评价</Tag>)
                        : null}
                    </Space>
                    {order.evaluationSummary?.commentText ? (
                      <Text type="secondary" className="kanban-eval-comment">
                        评价：{order.evaluationSummary.commentText}
                      </Text>
                    ) : null}
                    <div>
                      <Text type="secondary">
                        处理员工：
                        {order.processorName || order.acceptedByName || '-'}
                        {order.processorMobile || order.acceptedByMobile ? `（${order.processorMobile || order.acceptedByMobile}）` : ''}
                      </Text>
                    </div>
                    <div className="kanban-item-footer">
                      <Text type="secondary">{order.locationText || '-'}</Text>
                      <Text type="secondary">{formatDateTime(order.createdAt)}</Text>
                    </div>
                  </div>
                </List.Item>
              )}
            />
          )}
        </div>
      </div>
    );
  };

  return (
    <div className="page-stack kanban-console">
      {contextHolder}
      <Row gutter={[16, 16]}>
        <Col xs={24} md={6}><Card><Statistic title="待处理" value={summary.pendingCount} valueStyle={{ color: '#fa8c16' }} /></Card></Col>
        <Col xs={24} md={6}><Card><Statistic title="处理中" value={summary.inProgressCount} valueStyle={{ color: '#1677ff' }} /></Card></Col>
        <Col xs={24} md={6}><Card><Statistic title="超时工单" value={summary.overdueCount} valueStyle={{ color: '#ff4d4f' }} /></Card></Col>
        <Col xs={24} md={6}><Card><Statistic title="今日关闭" value={summary.todayClosedCount} valueStyle={{ color: '#52c41a' }} /></Card></Col>
      </Row>

      <Card className="kanban-distribution-card">
        <div className="kanban-distribution-track" aria-label="工单状态分布">
          <div className="kanban-distribution-segment pending" style={{ width: `${pendingRatio}%` }} />
          <div className="kanban-distribution-segment progress" style={{ width: `${inProgressRatio}%` }} />
          <div className="kanban-distribution-segment resolved" style={{ width: `${resolvedRatio}%` }} />
        </div>
        <div className="kanban-distribution-legend">
          <Space size={14} wrap>
            <Text type="secondary">待处理 {pendingRatio.toFixed(1)}%</Text>
            <Text type="secondary">进行中 {inProgressRatio.toFixed(1)}%</Text>
            <Text type="secondary">已解决 {resolvedRatio.toFixed(1)}%</Text>
          </Space>
        </div>
      </Card>

      <Card className="kanban-filter-card">
        <Space wrap>
          <RangePicker value={range} onChange={(v) => setRange((v as [Dayjs, Dayjs]) || null)} />
          <Select allowClear style={{ width: 160 }} placeholder="按类型筛选" options={CATEGORY_OPTIONS} value={category} onChange={(v) => setCategory(v)} />
          <Input style={{ width: 220 }} placeholder="楼栋/位置/内容" value={buildingKeyword} onChange={(e) => setBuildingKeyword(e.target.value)} />
          <InputNumber min={1} max={5} placeholder="最低评分" value={minStar} onChange={(v) => setMinStar(v ?? undefined)} />
          <InputNumber min={1} max={5} placeholder="最高评分" value={maxStar} onChange={(v) => setMaxStar(v ?? undefined)} />
          <Button className="kanban-batch-assign-btn" onClick={() => setBatchAssignModalOpen(true)} disabled={!selectedIds.length}>批量指派({selectedIds.length})</Button>
          <Button onClick={() => void loadKanban()}>刷新</Button>
          <Button loading={aiSummaryLoading} onClick={() => void generateAiSummary()}>AI总结</Button>
          <Button onClick={() => setAiSummaryModalOpen(true)} disabled={!aiSummary}>查看总结</Button>
          <Button onClick={() => setAiSummary('')} disabled={!aiSummary}>清空总结</Button>
          <Tag bordered={false} color="blue">当前工单总数 {totalCount}</Tag>
          <Tag bordered={false} color={overdueInBoard > 0 ? 'error' : 'success'}>看板逾期 {overdueInBoard}</Tag>
        </Space>
      </Card>

      <Card className="kanban-board-card">
        <div className="kanban-board">
          {renderColumn('待处理', kanbanData.pending, '暂无待处理工单', '#fa8c16')}
          {renderColumn('进行中', kanbanData.inProgress, '暂无进行中工单', '#1890ff')}
          {renderColumn('已解决', kanbanData.resolved, '暂无已解决工单', '#52c41a')}
        </div>
      </Card>

      <Modal
        title="AI运营总结"
        open={aiSummaryModalOpen}
        onCancel={() => setAiSummaryModalOpen(false)}
        width={960}
        footer={(
          <Space>
            <Button onClick={() => setAiSummaryModalOpen(false)}>关闭</Button>
            <Button
              danger
              disabled={!aiSummary}
              onClick={() => {
                setAiSummary('');
                setAiSummaryModalOpen(false);
              }}
            >
              清空总结
            </Button>
          </Space>
        )}
      >
        {aiSummary ? (
          <div style={{ maxHeight: '65vh', overflowY: 'auto', overflowX: 'auto' }}>
            <ReactMarkdown remarkPlugins={[remarkGfm]}>{aiSummary}</ReactMarkdown>
          </div>
        ) : (
          <Alert type="info" showIcon message="点击“AI总结”可基于当前筛选自动生成并保存总结。" />
        )}
      </Modal>

      <Drawer title="工单详情" open={detailDrawerOpen} onClose={() => setDetailDrawerOpen(false)} size="large" destroyOnClose className="workorder-detail-drawer">
        {selectedOrder ? (
          <div className="work-order-detail page-stack">
            <Card size="small" title="基础信息">
              <Descriptions column={1} size="small">
                <Descriptions.Item label="工单编号">{selectedOrder.code}</Descriptions.Item>
                <Descriptions.Item label="状态"><Tag color={statusLabel?.color}>{statusLabel?.label || selectedOrder.status}</Tag></Descriptions.Item>
                <Descriptions.Item label="类型">{CATEGORY_MAP[selectedOrder.category]}</Descriptions.Item>
                <Descriptions.Item label="位置">{selectedOrder.locationText || '-'}</Descriptions.Item>
                <Descriptions.Item label="内容">{selectedOrder.contentText || '-'}</Descriptions.Item>
                <Descriptions.Item label="处理员工">
                  {(selectedOrder.processorName || selectedOrder.acceptedByName || '-')
                    + ((selectedOrder.processorMobile || selectedOrder.acceptedByMobile)
                      ? `（${selectedOrder.processorMobile || selectedOrder.acceptedByMobile}）`
                      : '')}
                </Descriptions.Item>
              </Descriptions>
            </Card>

            <Space className="work-order-actions">
              <DetailActionBar
                targetId={selectedOrder.id}
                onEdit={() => {
                  if (selectedOrder.status === 'PENDING') {
                    setAssignModalOpen(true);
                    return;
                  }
                  if (selectedOrder.status === 'ASSIGNED' || selectedOrder.status === 'IN_PROGRESS') {
                    setProcessModalOpen(true);
                  }
                }}
                onFlow={() => {
                  if (selectedOrder.status === 'PENDING') {
                    void handleClaim(selectedOrder);
                    return;
                  }
                  if (selectedOrder.status === 'ASSIGNED' || selectedOrder.status === 'IN_PROGRESS') {
                    void handleComplete();
                  }
                }}
                onExport={() => msgApi.info('工单导出请使用看板导出功能')}
                onViewLogs={() => msgApi.info('处理记录已在当前详情页展示')}
              />
              {selectedOrder.status === 'PENDING' ? <Button onClick={() => void handleClaim(selectedOrder)}>接单</Button> : null}
              {selectedOrder.status === 'PENDING' ? <Button onClick={() => setAssignModalOpen(true)}>指派</Button> : null}
              {selectedOrder.status === 'ASSIGNED' || selectedOrder.status === 'IN_PROGRESS' ? <Button onClick={() => setProcessModalOpen(true)}>添加处理记录</Button> : null}
              {selectedOrder.status === 'ASSIGNED' || selectedOrder.status === 'IN_PROGRESS' ? <Button type="primary" onClick={() => void handleComplete()}>完成</Button> : null}
            </Space>

            <Card size="small" title="工单附件">
              {initialWorkOrderMedia.length ? (
                <Space direction="vertical" size={10} style={{ width: '100%' }}>
                  <Space wrap>
                    {initialWorkOrderMedia.filter((x) => x.isImage).map((x) => (
                      <a key={x.url} href={x.url} target="_blank" rel="noreferrer" title={x.name}>
                        <img
                          src={x.url}
                          alt={x.name}
                          style={{ width: 92, height: 92, objectFit: 'cover', borderRadius: 8, border: '1px solid #e5e7eb' }}
                        />
                      </a>
                    ))}
                  </Space>
                  <Space wrap>
                    {initialWorkOrderMedia.filter((x) => !x.isImage).map((x) => (
                      <a key={x.url} href={x.url} target="_blank" rel="noreferrer">{x.name || '附件下载'}</a>
                    ))}
                  </Space>
                </Space>
              ) : (
                <Text type="secondary">暂无附件</Text>
              )}
            </Card>

            {(selectedOrder.status === 'COMPLETED' || selectedOrder.status === 'CLOSED') ? (
              <Card size="small" title="业主评价">
                {selectedOrder.evaluationSummary ? (
                  <Space direction="vertical" size={10} style={{ width: '100%' }}>
                    <Space wrap>
                      <Tag color="gold">评分 {selectedOrder.evaluationSummary.star || 0} 分</Tag>
                      {selectedOrder.evaluationSummary.isEdited ? <Tag color="processing">已修改</Tag> : null}
                      <Text type="secondary">
                        评价时间：{formatDateTime(selectedOrder.evaluationSummary.evaluatedAt)}
                      </Text>
                    </Space>
                    {(selectedOrder.evaluationSummary.tagNames || []).length ? (
                      <Space wrap>
                        {(selectedOrder.evaluationSummary.tagNames || []).map((tag) => (
                          <Tag key={tag}>{tag}</Tag>
                        ))}
                      </Space>
                    ) : null}
                    <Text>{selectedOrder.evaluationSummary.commentText || '业主未填写评价内容'}</Text>
                  </Space>
                ) : (
                  <Text type="secondary">业主暂未评价</Text>
                )}
              </Card>
            ) : null}

            <Card size="small" title={<>在线沟通 <Badge count={imUnread} /></>} className="work-order-chat-card">
              <div className="work-order-chat-scroll">
                <List
                  size="small"
                  dataSource={imMessages}
                  locale={{ emptyText: '暂无在线沟通消息' }}
                  className="work-order-chat-list"
                  renderItem={(msg) => {
                    const mine = msg.senderId === operatorId;
                    return (
                      <List.Item className={`work-order-chat-item ${mine ? 'is-mine' : 'is-other'}`}>
                        <Text className="work-order-chat-meta">
                          {mine ? '我' : `用户${msg.senderId}`} · {formatDateTime(msg.createdAt)}
                        </Text>
                        <div className="work-order-chat-bubble">
                          {msg.msgType === 'TEXT' ? <Text>{msg.filteredContent || msg.content}</Text> : msg.msgType === 'IMAGE' ? (() => {
                            const f = parseImFileContent(msg.content || msg.filteredContent || '');
                            const imageUrl = appendImRequesterId(f.url, operatorId);
                            return imageUrl ? <a href={imageUrl} target="_blank" rel="noreferrer"><img src={imageUrl} alt={f.name} className="work-order-chat-image" /></a> : <Text type="secondary">图片地址无效</Text>;
                          })() : (() => { const f = parseImFileContent(msg.content || msg.filteredContent || ''); const fileUrl = appendImRequesterId(f.url, operatorId); return fileUrl ? <a href={fileUrl} target="_blank" rel="noreferrer">{f.name}</a> : <Text type="secondary">附件地址无效</Text>; })()}
                        </div>
                      </List.Item>
                    );
                  }}
                />
              </div>
              <div className="work-order-chat-composer">
                <Input
                  disabled={imReadOnly}
                  placeholder={imReadOnly ? '工单已完工或关闭，不能发送消息' : '输入消息'}
                  value={imInput}
                  onChange={(e) => setImInput(e.target.value)}
                  onPressEnter={() => void sendImText()}
                />
                <div className="work-order-chat-actions">
                  <Upload disabled={imReadOnly} showUploadList={false} customRequest={(o) => void sendImFile(o, 'IMAGE')} accept="image/*">
                    <Button disabled={imReadOnly}>发图片</Button>
                  </Upload>
                  <Button disabled={imReadOnly} type="primary" onClick={() => void sendImText()}>发送</Button>
                </div>
              </div>
            </Card>

            <Card size="small" title={'\u5904\u7406\u8bb0\u5f55'} className="work-order-timeline">
              <Timeline
                mode="left"
                items={timeline.map((item) => {
                  const mediaList = (item.mediaUrls || '').split(',').map((v) => v.trim()).filter(Boolean);
                  return {
                    color: item.actionType === 'COMPLETE' ? 'green' : 'blue',
                    children: (
                      <div className="timeline-card">
                        <div className="timeline-card-head">
                          <Text strong>{item.operatorName || '-'}</Text>
                          <Text type="secondary" style={{ fontSize: 12 }}>{formatDateTime(item.createdAt)}</Text>
                        </div>
                        <Text>{item.contentText || '-'}</Text>
                        {mediaList.length ? (
                          <div style={{ marginTop: 8 }}>
                            <Space wrap>
                              {mediaList.map((url, index) => (
                                isImageProcessMedia(url, attachments)
                                  ? (
                                    <a key={`${url}-${index}`} href={url} target="_blank" rel="noreferrer">
                                      <img src={url} alt={`process-image-${index + 1}`} style={{ width: 72, height: 72, objectFit: 'cover', borderRadius: 6 }} />
                                    </a>
                                  )
                                  : (
                                    <a key={`${url}-${index}`} href={url} target="_blank" rel="noreferrer">{`\u9644\u4ef6\u4e0b\u8f7d${mediaList.length > 1 ? index + 1 : ''}`}</a>
                                  )
                              ))}
                            </Space>
                          </div>
                        ) : null}
                      </div>
                    ),
                  };
                })}
              />
            </Card>
          </div>
        ) : null}
      </Drawer>

      <Modal title="指派工单" open={assignModalOpen} onOk={() => void handleAssign()} onCancel={() => setAssignModalOpen(false)}>
        <Form form={assignForm} layout="vertical">
          <Form.Item name="assigneeId" label="指派给" rules={[{ required: true, message: '请选择人员' }]}>
            <Select placeholder="选择员工" options={assigneeOptions} showSearch optionFilterProp="label" />
          </Form.Item>
          <Form.Item name="remark" label="备注"><Input.TextArea rows={3} placeholder="填写备注" /></Form.Item>
        </Form>
      </Modal>

      <Modal title="批量指派" open={batchAssignModalOpen} onOk={() => void handleBatchAssign()} onCancel={() => setBatchAssignModalOpen(false)}>
        <Form form={batchAssignForm} layout="vertical">
          <Form.Item label="已选工单">
            {selectedOrderLabels.length ? (
              <Space wrap size={[8, 8]}>
                {selectedOrderLabels.map((label) => (
                  <Tag key={label} color="blue">{label}</Tag>
                ))}
              </Space>
            ) : (
              <Text type="secondary">暂无已选工单</Text>
            )}
          </Form.Item>
          <Form.Item name="assigneeId" label="指派给" rules={[{ required: true, message: '请选择人员' }]}>
            <Select placeholder="选择员工" options={assigneeOptions} showSearch optionFilterProp="label" />
          </Form.Item>
          <Form.Item name="remark" label="备注"><Input.TextArea rows={3} placeholder="填写备注" /></Form.Item>
        </Form>
      </Modal>

      <Modal title="添加处理记录" open={processModalOpen} onOk={() => void handleProcess()} onCancel={() => setProcessModalOpen(false)}>
        <Form form={processForm} layout="vertical">
          <Form.Item name="contentText" label="处理内容" rules={[{ required: true, message: '请输入处理内容' }]}>
            <Input.TextArea rows={4} placeholder="描述处理过程" />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
