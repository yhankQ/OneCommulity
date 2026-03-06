import { Button, Card, Descriptions, Drawer, Form, Input, Select, Space, Statistic, Table, Tabs, Tag, Typography, message } from 'antd';
import dayjs from 'dayjs';
import { useEffect, useMemo, useState } from 'react';
import {
  acceptFeedback,
  assignFeedback,
  batchAssignFeedback,
  batchCloseFeedback,
  closeFeedback,
  convertFeedbackToWorkOrder,
  getAdminFeedbackDetail,
  getFeedbackHotspots,
  getFeedbackStaffBenchmark,
  getFeedbackStatsSummary,
  getFeedbackStatsTrend,
  getFeedbackTypeDistribution,
  listAdminFeedback,
  listFeedbackProcessConfig,
  listFeedbackReplyTemplates,
  listFeedbackTypeConfig,
  processFeedback,
  rejectFeedback,
  replyFeedback,
  saveFeedbackProcessConfig,
  saveFeedbackReplyTemplate,
  saveFeedbackTypeConfig,
} from '../api/feedback';
import { listStaff } from '../api/staff';
import type { OwnerFeedbackDetail, OwnerFeedbackItem } from '../api/types';
import { readSession } from '../session';
import { exportRowsToExcel } from '../utils/excel';
import { friendlyTime } from '../utils/time';

const ACTION_MAP: Record<string, string> = {
  CREATE: '提交',
  URGE: '催办',
  OWNER_COMMENT: '追加留言',
  EVALUATE: '评价',
  ACCEPT: '受理',
  ASSIGN: '指派',
  PROCESS: '处理进展',
  REPLY: '回复',
  CLOSE: '结案',
  REJECT: '驳回',
  TO_WORK_ORDER: '转工单',
};

const STATUS_MAP: Record<string, { label: string; color: string }> = {
  PENDING: { label: '待受理', color: 'default' },
  ACCEPTED: { label: '已受理', color: 'processing' },
  PROCESSING: { label: '处理中', color: 'blue' },
  REPLIED: { label: '已回复', color: 'purple' },
  CLOSED: { label: '已关闭', color: 'green' },
  REJECTED: { label: '已驳回', color: 'red' },
};

const TYPE_MAP: Record<string, string> = {
  COMPLAINT: '投诉',
  SUGGESTION: '建议',
  REPORT: '举报',
  PRAISE: '表扬',
};

const URGENCY_MAP: Record<string, string> = {
  NORMAL: '普通',
  URGENT: '紧急',
  VERY_URGENT: '非常紧急',
};

export function FeedbackManagementPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const session = readSession();
  const operatorId = session?.userId || 1;
  const operatorName = session?.name || '管理员';

  const [loading, setLoading] = useState(false);
  const [list, setList] = useState<OwnerFeedbackItem[]>([]);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(20);
  const [total, setTotal] = useState(0);
  const [selectedRowKeys, setSelectedRowKeys] = useState<Array<string | number>>([]);

  const [status, setStatus] = useState<string>();
  const [type, setType] = useState<string>();
  const [urgency, setUrgency] = useState<string>();
  const [keyword, setKeyword] = useState('');
  const [quickFilter, setQuickFilter] = useState<'TODAY_NEW' | 'PENDING' | 'OVERTIME' | undefined>();

  const [detailOpen, setDetailOpen] = useState(false);
  const [detail, setDetail] = useState<OwnerFeedbackDetail | null>(null);
  const [detailLoading, setDetailLoading] = useState(false);

  const [replyForm] = Form.useForm<{ contentText: string; privateReply: boolean }>();
  const [processForm] = Form.useForm<{ contentText: string; nextStatus?: string }>();
  const [assignForm] = Form.useForm<{ assigneeId: number; noteText?: string }>();
  const [batchAssignForm] = Form.useForm<{ assigneeId: number; noteText?: string }>();
  const [staffOptions, setStaffOptions] = useState<Array<{ label: string; value: number; name: string }>>([]);
  const [staffLoading, setStaffLoading] = useState(false);

  const [summary, setSummary] = useState<any>({});
  const [trend, setTrend] = useState<Array<{ bucket: string; count: number }>>([]);
  const [distribution, setDistribution] = useState<Array<{ typeCode: string; count: number }>>([]);
  const [hotspots, setHotspots] = useState<Array<{ location: string; count: number }>>([]);
  const [benchmark, setBenchmark] = useState<Array<{ staffId: number; staffName: string; handledCount: number; closedCount: number; averageStar: number; averageHours: number }>>([]);

  const [typeConfigs, setTypeConfigs] = useState<any[]>([]);
  const [processConfigs, setProcessConfigs] = useState<any[]>([]);
  const [templates, setTemplates] = useState<any[]>([]);
  const [typeCfgForm] = Form.useForm();
  const [processCfgForm] = Form.useForm();
  const [templateForm] = Form.useForm();

  const loadData = async (
    nextPage = page,
    nextSize = pageSize,
    overrides?: Partial<{
      status: string | undefined;
      type: string | undefined;
      urgency: string | undefined;
      keyword: string;
      quickFilter: 'TODAY_NEW' | 'PENDING' | 'OVERTIME' | undefined;
    }>,
  ) => {
    const has = <K extends string>(key: K) => Boolean(overrides && Object.prototype.hasOwnProperty.call(overrides, key));
    const effectiveStatus = has('status') ? overrides?.status : status;
    const effectiveType = has('type') ? overrides?.type : type;
    const effectiveUrgency = has('urgency') ? overrides?.urgency : urgency;
    const effectiveKeyword = has('keyword') ? overrides?.keyword : keyword;
    const effectiveQuickFilter = has('quickFilter') ? overrides?.quickFilter : quickFilter;

    setLoading(true);
    try {
      const data = await listAdminFeedback({
        status: effectiveStatus,
        type: effectiveType,
        urgency: effectiveUrgency,
        keyword: effectiveKeyword || undefined,
        quickFilter: effectiveQuickFilter,
        page: nextPage - 1,
        size: nextSize,
      });
      setList(data.content || []);
      setTotal(data.totalElements || 0);
      setPage(nextPage);
      setPageSize(nextSize);
    } catch (error) {
      msgApi.error((error as Error).message);
    } finally {
      setLoading(false);
    }
  };

  const loadStats = async () => {
    try {
      const [s, t, d, h, b] = await Promise.all([
        getFeedbackStatsSummary(),
        getFeedbackStatsTrend({ granularity: 'DAY' }),
        getFeedbackTypeDistribution(),
        getFeedbackHotspots(),
        getFeedbackStaffBenchmark(),
      ]);
      setSummary(s || {});
      setTrend(t || []);
      setDistribution(d || []);
      setHotspots(h || []);
      setBenchmark(b || []);
    } catch (error) {
      msgApi.error((error as Error).message);
    }
  };

  const loadConfig = async () => {
    try {
      const [types, process, replies] = await Promise.all([
        listFeedbackTypeConfig(),
        listFeedbackProcessConfig(),
        listFeedbackReplyTemplates(),
      ]);
      setTypeConfigs(types || []);
      setProcessConfigs(process || []);
      setTemplates(replies || []);
    } catch (error) {
      msgApi.error((error as Error).message);
    }
  };

  const searchStaff = async (keywordText?: string) => {
    setStaffLoading(true);
    try {
      const res = await listStaff({ page: 0, size: 100, keyword: keywordText?.trim() || undefined });
      const options = (res.content || []).map((x) => ({
        value: x.id,
        name: x.name || '',
        label: `${x.name || '未命名'} / ${x.mobile || '-'}`,
      }));
      setStaffOptions(options);
    } finally {
      setStaffLoading(false);
    }
  };

  useEffect(() => {
    void loadData(1, pageSize);
    void loadStats();
    void loadConfig();
    void searchStaff();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const openDetail = async (id: number) => {
    setDetailOpen(true);
    setDetailLoading(true);
    try {
      const data = await getAdminFeedbackDetail(id);
      setDetail(data);
    } catch (error) {
      msgApi.error((error as Error).message);
    } finally {
      setDetailLoading(false);
    }
  };

  const selectedIds = useMemo(() => selectedRowKeys.map((x) => Number(x)).filter((x) => Number.isFinite(x)), [selectedRowKeys]);
  const handleResetFilters = () => {
    setStatus(undefined);
    setType(undefined);
    setUrgency(undefined);
    setKeyword('');
    setQuickFilter(undefined);
    void loadData(1, pageSize, {
      status: undefined,
      type: undefined,
      urgency: undefined,
      keyword: '',
      quickFilter: undefined,
    });
  };

  const printDetail = (item: OwnerFeedbackDetail) => {
    const win = window.open('', '_blank');
    if (!win) {
      msgApi.warning('浏览器拦截了打印窗口，请允许弹窗后重试');
      return;
    }
    const progressHtml = (item.progressList || [])
      .map((p) => `<tr><td>${p.actionType || '-'}</td><td>${p.operatorName || '-'}</td><td>${p.contentText || '-'}</td><td>${p.createdAt || '-'}</td></tr>`)
      .join('');

    win.document.write(`
      <html>
      <head>
        <meta charset="utf-8" />
        <title>投诉处理记录-${item.feedbackNo}</title>
        <style>
          body { font-family: "Microsoft YaHei", Arial, sans-serif; padding: 24px; color: #1f2937; }
          h2 { margin: 0 0 12px; }
          .meta { margin-bottom: 14px; line-height: 1.8; }
          table { width: 100%; border-collapse: collapse; }
          th, td { border: 1px solid #d1d5db; padding: 8px; font-size: 13px; text-align: left; vertical-align: top; }
          th { background: #f3f4f6; }
        </style>
      </head>
      <body>
        <h2>投诉处理记录</h2>
        <div class="meta">
          <div>单号：${item.feedbackNo}</div>
          <div>标题：${item.title}</div>
          <div>业主：${item.ownerName || '-'} / ${item.ownerMobile || '-'}</div>
          <div>状态：${STATUS_MAP[item.statusCode]?.label || '未知状态'}</div>
          <div>导出时间：${dayjs().format('YYYY-MM-DD HH:mm:ss')}</div>
        </div>
        <table>
          <thead>
            <tr><th>动作</th><th>处理人</th><th>内容</th><th>时间</th></tr>
          </thead>
          <tbody>${progressHtml || '<tr><td colspan="4">无处理记录</td></tr>'}</tbody>
        </table>
      </body>
      </html>
    `);
    win.document.close();
    win.focus();
    win.print();
  };

  return (
    <div className="page-stack admin-list-console feedback-console">
      {contextHolder}
      <Tabs
        className="feedback-tabs"
        defaultActiveKey="list"
        items={[
          {
            key: 'list',
            label: '投诉处理',
            children: (
              <Space direction="vertical" style={{ width: '100%' }} size={16}>
                <Card variant="borderless" className="staff-filter-card feedback-filter-card">
                  <div className="feedback-filter-toolbar">
                    <Button type={quickFilter === 'TODAY_NEW' ? 'primary' : 'default'} onClick={() => { setQuickFilter('TODAY_NEW'); void loadData(1, pageSize, { quickFilter: 'TODAY_NEW' }); }}>今日新增</Button>
                    <Button type={quickFilter === 'PENDING' ? 'primary' : 'default'} onClick={() => { setQuickFilter('PENDING'); void loadData(1, pageSize, { quickFilter: 'PENDING' }); }}>待处理</Button>
                    <Button danger={quickFilter === 'OVERTIME'} type={quickFilter === 'OVERTIME' ? 'primary' : 'default'} onClick={() => { setQuickFilter('OVERTIME'); void loadData(1, pageSize, { quickFilter: 'OVERTIME' }); }}>超期未处理</Button>
                    <Button onClick={() => { setQuickFilter(undefined); void loadData(1, pageSize, { quickFilter: undefined }); }}>清除快捷筛选</Button>
                  </div>
                  <div className="feedback-filter-toolbar" style={{ marginTop: 12 }}>
                    <Select allowClear style={{ width: 140 }} placeholder="状态" value={status} onChange={setStatus} options={Object.entries(STATUS_MAP).map(([value, item]) => ({ value, label: item.label }))} />
                    <Select allowClear style={{ width: 140 }} placeholder="类型" value={type} onChange={setType} options={Object.entries(TYPE_MAP).map(([value, label]) => ({ value, label }))} />
                    <Select allowClear style={{ width: 140 }} placeholder="紧急程度" value={urgency} onChange={setUrgency} options={Object.entries(URGENCY_MAP).map(([value, label]) => ({ value, label }))} />
                    <Input.Search style={{ width: 260 }} placeholder="搜索标题/内容/单号" value={keyword} onChange={(e) => setKeyword(e.target.value)} onSearch={() => void loadData(1, pageSize)} />
                    <Button type="primary" onClick={() => void loadData(1, pageSize)}>查询</Button>
                    <Button onClick={handleResetFilters}>重置</Button>
                    <Button onClick={() => exportRowsToExcel(`投诉建议_${dayjs().format('YYYY-MM-DD')}`, ['单号', '标题', '状态', '类型', '紧急程度', '业主', '手机号', '催办次数', '创建时间'], list.map((x) => [x.feedbackNo, x.title, STATUS_MAP[x.statusCode]?.label || '未知状态', TYPE_MAP[x.typeCode] || '未知类型', URGENCY_MAP[x.urgencyCode] || '未知紧急度', x.ownerName || '-', x.ownerMobile || '-', x.urgeCount || 0, x.createdAt || '-']))}>导出 Excel</Button>
                  </div>
                </Card>

                <Card variant="borderless" className="staff-table-card feedback-table-card">
                  <Space wrap style={{ marginBottom: 12, width: '100%', justifyContent: 'space-between' }}>
                    <Form
                      form={batchAssignForm}
                      layout="inline"
                      onFinish={async (values) => {
                        if (!selectedIds.length) {
                          msgApi.warning('请先勾选要指派的记录');
                          return;
                        }
                        const selected = staffOptions.find((x) => x.value === Number(values.assigneeId));
                        await batchAssignFeedback({ ids: selectedIds, operatorId, assigneeId: Number(values.assigneeId), assigneeName: selected?.name, noteText: values.noteText });
                        msgApi.success('批量指派成功');
                        setSelectedRowKeys([]);
                        await loadData(page, pageSize);
                      }}
                    >
                      <Form.Item name="assigneeId" rules={[{ required: true, message: '请选择负责人' }]}>
                        <Select
                          showSearch
                          filterOption={false}
                          style={{ width: 260 }}
                          placeholder="搜索负责人姓名/手机号"
                          options={staffOptions}
                          loading={staffLoading}
                          onSearch={(v) => void searchStaff(v)}
                        />
                      </Form.Item>
                      <Form.Item name="noteText"><Input style={{ width: 180 }} placeholder="备注" /></Form.Item>
                      <Form.Item><Button htmlType="submit">批量指派</Button></Form.Item>
                    </Form>
                    <Space>
                      <Button
                        danger
                        onClick={async () => {
                          if (!selectedIds.length) {
                            msgApi.warning('请先勾选要关闭的记录');
                            return;
                          }
                          await batchCloseFeedback({ ids: selectedIds, operatorId, operatorName, summaryText: '批量结案' });
                          msgApi.success('批量关闭成功');
                          setSelectedRowKeys([]);
                          await loadData(page, pageSize);
                        }}
                      >
                        批量关闭
                      </Button>
                    </Space>
                  </Space>

                  <Table
                    rowKey="id"
                    loading={loading}
                    dataSource={list}
                    rowSelection={{ selectedRowKeys, onChange: setSelectedRowKeys }}
                    columns={[
                      { title: '单号', dataIndex: 'feedbackNo', width: 170 },
                      { title: '标题', dataIndex: 'title' },
                      { title: '类型', dataIndex: 'typeCode', width: 100, render: (v: string) => TYPE_MAP[v] || '未知类型' },
                      { title: '紧急程度', dataIndex: 'urgencyCode', width: 110, render: (v: string) => URGENCY_MAP[v] || '未知紧急度' },
                      { title: '状态', dataIndex: 'statusCode', width: 110, render: (value: string) => <Tag color={STATUS_MAP[value]?.color || 'default'}>{STATUS_MAP[value]?.label || '未知状态'}</Tag> },
                      { title: '业主', width: 170, render: (_, row: OwnerFeedbackItem) => `${row.ownerName || '-'} / ${row.ownerMobile || '-'}` },
                      { title: '催办', dataIndex: 'urgeCount', width: 80 },
                      { title: '时间', dataIndex: 'createdAt', width: 140, render: (v?: string) => friendlyTime(v) },
                      {
                        title: '操作',
                        width: 180,
                        render: (_, row: OwnerFeedbackItem) => (
                          <Space size={4}>
                            <Button type="link" onClick={() => void openDetail(row.id)}>详情</Button>
                            <Button
                              type="link"
                              disabled={['CLOSED', 'REJECTED'].includes(row.statusCode)}
                              onClick={async () => {
                                try {
                                  const result = await convertFeedbackToWorkOrder(row.id, operatorId);
                                  msgApi.success(`已转工单：${result.workOrderCode || result.workOrderId}`);
                                  await loadData(page, pageSize);
                                } catch (error) {
                                  msgApi.error((error as Error).message || '转工单失败');
                                }
                              }}
                            >
                              转工单</Button>
                          </Space>
                        ),
                      },
                    ]}
                    pagination={{ current: page, pageSize, total, showSizeChanger: true, onChange: (p, s) => void loadData(p, s) }}
                  />
                </Card>
              </Space>
            ),
          },
          {
            key: 'stats',
            label: '统计分析',
            children: (
              <Space direction="vertical" style={{ width: '100%' }} size={16}>
                <Card variant="borderless" className="staff-filter-card feedback-stats-actions">
                  <Space wrap>
                    <Button onClick={() => void loadStats()}>刷新统计</Button>
                    <Button onClick={() => exportRowsToExcel(`投诉趋势_${dayjs().format('YYYY-MM-DD')}`, ['时间桶', '数量'], trend.map((x) => [x.bucket, x.count]))}>导出趋势</Button>
                    <Button onClick={() => exportRowsToExcel(`处理标兵_${dayjs().format('YYYY-MM-DD')}`, ['员工ID', '员工姓名', '处理单量', '结案单量', '平均评分', '平均处理时长(小时)'], benchmark.map((x) => [x.staffId, x.staffName, x.handledCount, x.closedCount, Number(x.averageStar || 0).toFixed(2), Number(x.averageHours || 0).toFixed(1)]))}>导出标兵</Button>
                  </Space>
                </Card>
                <Space wrap className="feedback-stats-grid">
                  <Card><Statistic title="总量" value={summary.totalCount || 0} /></Card>
                  <Card><Statistic title="投诉" value={summary.complaintCount || 0} /></Card>
                  <Card><Statistic title="建议" value={summary.suggestionCount || 0} /></Card>
                  <Card><Statistic title="举报" value={summary.reportCount || 0} /></Card>
                  <Card><Statistic title="表扬" value={summary.praiseCount || 0} /></Card>
                  <Card><Statistic title="超期" value={summary.overtimeCount || 0} /></Card>
                  <Card><Statistic title="平均处理时长(小时)" value={Number(summary.averageProcessHours || 0).toFixed(1)} /></Card>
                  <Card><Statistic title="满意度均分" value={Number(summary.averageStar || 0).toFixed(2)} /></Card>
                </Space>
                <Card title="趋势">
                  <Table rowKey="bucket" pagination={false} dataSource={trend} columns={[{ title: '时间', dataIndex: 'bucket' }, { title: '数量', dataIndex: 'count' }]} />
                </Card>
                <Card title="类型分布">
                  <Table rowKey="typeCode" pagination={false} dataSource={distribution} columns={[{ title: '类型', dataIndex: 'typeCode', render: (v: string) => TYPE_MAP[v] || '未知类型' }, { title: '数量', dataIndex: 'count' }]} />
                </Card>
                <Card title="投诉热点 TOP10">
                  <Table rowKey="location" pagination={false} dataSource={hotspots} columns={[{ title: '区域/位置', dataIndex: 'location' }, { title: '次数', dataIndex: 'count' }]} />
                </Card>
                <Card title="处理标兵排行">
                  <Table
                    rowKey="staffId"
                    pagination={false}
                    dataSource={benchmark}
                    columns={[
                      { title: '排名', width: 80, render: (_, __, idx) => idx + 1 },
                      { title: '员工', dataIndex: 'staffName' },
                      { title: '处理单量', dataIndex: 'handledCount' },
                      { title: '结案量', dataIndex: 'closedCount' },
                      { title: '平均评分', dataIndex: 'averageStar', render: (v: number) => Number(v || 0).toFixed(2) },
                      { title: '平均处理时长(小时)', dataIndex: 'averageHours', render: (v: number) => Number(v || 0).toFixed(1) },
                    ]}
                  />
                </Card>
              </Space>
            ),
          },
          {
            key: 'config',
            label: '系统配置',
            children: (
              <Space direction="vertical" style={{ width: '100%' }} size={16}>
                <Card title="类型配置" extra={<Button onClick={() => void loadConfig()}>刷新</Button>}>
                  <Form
                    form={typeCfgForm}
                    layout="inline"
                    onFinish={async (values) => {
                      await saveFeedbackTypeConfig(values);
                      msgApi.success('类型配置已保存');
                      typeCfgForm.resetFields();
                      await loadConfig();
                    }}
                  >
                    <Form.Item name="typeCode" rules={[{ required: true }]}><Select style={{ width: 120 }} placeholder="类型" options={Object.entries(TYPE_MAP).map(([value, label]) => ({ value, label }))} /></Form.Item>
                    <Form.Item name="subTypeCode" rules={[{ required: true }]}><Input style={{ width: 140 }} placeholder="子类编码" /></Form.Item>
                    <Form.Item name="subTypeName" rules={[{ required: true }]}><Input style={{ width: 160 }} placeholder="子类名称" /></Form.Item>
                    <Form.Item name="sortNo"><Input style={{ width: 100 }} placeholder="排序" /></Form.Item>
                    <Form.Item><Button htmlType="submit">保存</Button></Form.Item>
                  </Form>
                  <Table style={{ marginTop: 12 }} rowKey="id" size="small" pagination={false} dataSource={typeConfigs} columns={[{ title: '类型', dataIndex: 'typeCode', render: (v: string) => TYPE_MAP[v] || '未知类型' }, { title: '子类编码', dataIndex: 'subTypeCode' }, { title: '子类名称', dataIndex: 'subTypeName' }, { title: '启用', dataIndex: 'enabled', render: (v: boolean) => (v ? '是' : '否') }, { title: '排序', dataIndex: 'sortNo' }]} />
                </Card>

                <Card title="处理时限配置">
                  <Form
                    form={processCfgForm}
                    layout="inline"
                    onFinish={async (values) => {
                      await saveFeedbackProcessConfig({
                        typeCode: values.typeCode,
                        limitHours: Number(values.limitHours || 24),
                        urgeMaxCount: Number(values.urgeMaxCount || 10),
                        overtimeAutoRemind: values.overtimeAutoRemind !== false,
                        overtimeAutoEscalate: !!values.overtimeAutoEscalate,
                      });
                      msgApi.success('处理规则已保存');
                      processCfgForm.resetFields();
                      await loadConfig();
                    }}
                  >
                    <Form.Item name="typeCode" rules={[{ required: true }]}><Select style={{ width: 120 }} placeholder="类型" options={Object.entries(TYPE_MAP).map(([value, label]) => ({ value, label }))} /></Form.Item>
                    <Form.Item name="limitHours" rules={[{ required: true }]}><Input style={{ width: 120 }} placeholder="时限小时" /></Form.Item>
                    <Form.Item name="urgeMaxCount" rules={[{ required: true }]}><Input style={{ width: 120 }} placeholder="催办上限" /></Form.Item>
                    <Form.Item name="overtimeAutoRemind" initialValue={true}><Select style={{ width: 130 }} options={[{ label: '超时提醒', value: true }, { label: '不提醒', value: false }]} /></Form.Item>
                    <Form.Item name="overtimeAutoEscalate" initialValue={false}><Select style={{ width: 130 }} options={[{ label: '自动升级', value: true }, { label: '不升级', value: false }]} /></Form.Item>
                    <Form.Item><Button htmlType="submit">保存</Button></Form.Item>
                  </Form>
                  <Table style={{ marginTop: 12 }} rowKey="id" size="small" pagination={false} dataSource={processConfigs} columns={[{ title: '类型', dataIndex: 'typeCode', render: (v: string) => TYPE_MAP[v] || '未知类型' }, { title: '时限(小时)', dataIndex: 'limitHours' }, { title: '催办上限', dataIndex: 'urgeMaxCount' }, { title: '超时提醒', dataIndex: 'overtimeAutoRemind', render: (v: boolean) => (v ? '是' : '否') }, { title: '自动升级', dataIndex: 'overtimeAutoEscalate', render: (v: boolean) => (v ? '是' : '否') }]} />
                </Card>

                <Card title="回复模板配置">
                  <Form
                    form={templateForm}
                    layout="inline"
                    onFinish={async (values) => {
                      await saveFeedbackReplyTemplate({ templateName: values.templateName, templateText: values.templateText, sortNo: Number(values.sortNo || 100), enabled: values.enabled !== false });
                      msgApi.success('模板已保存');
                      templateForm.resetFields();
                      await loadConfig();
                    }}
                  >
                    <Form.Item name="templateName" rules={[{ required: true }]}><Input style={{ width: 180 }} placeholder="模板名称" /></Form.Item>
                    <Form.Item name="templateText" rules={[{ required: true }]}><Input style={{ width: 360 }} placeholder="模板内容" /></Form.Item>
                    <Form.Item name="sortNo"><Input style={{ width: 100 }} placeholder="排序" /></Form.Item>
                    <Form.Item name="enabled" initialValue={true}><Select style={{ width: 100 }} options={[{ label: '启用', value: true }, { label: '禁用', value: false }]} /></Form.Item>
                    <Form.Item><Button htmlType="submit">保存</Button></Form.Item>
                  </Form>
                  <Table style={{ marginTop: 12 }} rowKey="id" size="small" pagination={false} dataSource={templates} columns={[{ title: '模板名', dataIndex: 'templateName' }, { title: '模板内容', dataIndex: 'templateText' }, { title: '启用', dataIndex: 'enabled', render: (v: boolean) => (v ? '是' : '否') }, { title: '排序', dataIndex: 'sortNo' }]} />
                </Card>
              </Space>
            ),
          },
        ]}
      />

      <Drawer title="投诉详情" open={detailOpen} onClose={() => setDetailOpen(false)} width={940} className="feedback-detail-drawer">
        {detailLoading || !detail ? (
          <Typography.Text type="secondary">加载中...</Typography.Text>
        ) : (
          <Space direction="vertical" size={14} style={{ width: '100%' }} className="feedback-detail-stack">
            <Descriptions bordered size="small" column={2}>
              <Descriptions.Item label="单号">{detail.feedbackNo}</Descriptions.Item>
              <Descriptions.Item label="状态">{STATUS_MAP[detail.statusCode]?.label || '未知状态'}</Descriptions.Item>
              <Descriptions.Item label="标题">{detail.title}</Descriptions.Item>
              <Descriptions.Item label="类型">{TYPE_MAP[detail.typeCode] || '未知类型'}</Descriptions.Item>
              <Descriptions.Item label="位置">{detail.locationText || '-'}</Descriptions.Item>
              <Descriptions.Item label="催办次数">{detail.urgeCount || 0}</Descriptions.Item>
              <Descriptions.Item label="业主">{detail.ownerName || '-'}</Descriptions.Item>
              <Descriptions.Item label="手机">{detail.ownerMobile || '-'}</Descriptions.Item>
            </Descriptions>
            <Card size="small" title="投诉内容">{detail.contentText}</Card>
            <Card
              size="small"
              title="处理时间线"
              extra={<Button onClick={() => printDetail(detail)}>打印处理记录</Button>}
            >
              {detail.progressList?.map((item) => (
                <div key={item.id} className="feedback-timeline-item">
                  <div className="feedback-timeline-head">
                    <Tag>{ACTION_MAP[item.actionType] || '其他动作'}</Tag>
                    <Typography.Text type="secondary">{friendlyTime(item.createdAt)}</Typography.Text>
                  </div>
                  <Typography.Text className="feedback-timeline-operator" strong>{item.operatorName || '-'}</Typography.Text>
                  <Typography.Paragraph className="feedback-timeline-content">{item.contentText || '-'}</Typography.Paragraph>
                </div>
              ))}
            </Card>
            {detail.statusCode !== 'CLOSED' ? (
              <>
                <Card size="small" title="受理/指派">
                  <Space wrap>
                    <Button
                      onClick={async () => {
                        await acceptFeedback(detail.id, { operatorId, noteText: '已受理' });
                        msgApi.success('已受理');
                        await openDetail(detail.id);
                        await loadData(page, pageSize);
                      }}
                    >
                      受理
                    </Button>
                    <Form
                      form={assignForm}
                      layout="inline"
                      onFinish={async (values) => {
                        const selected = staffOptions.find((x) => x.value === Number(values.assigneeId));
                        await assignFeedback(detail.id, { operatorId, assigneeId: Number(values.assigneeId), assigneeName: selected?.name, noteText: values.noteText });
                        msgApi.success('已指派');
                        await openDetail(detail.id);
                        await loadData(page, pageSize);
                      }}
                    >
                      <Form.Item name="assigneeId" rules={[{ required: true, message: '请选择负责人' }]}>
                        <Select
                          showSearch
                          filterOption={false}
                          style={{ width: 260 }}
                          placeholder="搜索负责人姓名/手机号"
                          options={staffOptions}
                          loading={staffLoading}
                          onSearch={(v) => void searchStaff(v)}
                        />
                      </Form.Item>
                      <Form.Item name="noteText"><Input style={{ width: 180 }} placeholder="指派备注" /></Form.Item>
                      <Form.Item><Button htmlType="submit">指派</Button></Form.Item>
                    </Form>
                  </Space>
                </Card>
                <Card size="small" title="处理记录">
                  <Form
                    form={processForm}
                    layout="inline"
                    onFinish={async (values) => {
                      await processFeedback(detail.id, { operatorId, operatorName, contentText: values.contentText, nextStatus: values.nextStatus });
                      msgApi.success('处理记录已添加');
                      processForm.resetFields();
                      await openDetail(detail.id);
                      await loadData(page, pageSize);
                    }}
                  >
                    <Form.Item name="contentText" rules={[{ required: true, message: '请输入处理内容' }]}><Input style={{ width: 280 }} placeholder="处理内容" /></Form.Item>
                    <Form.Item name="nextStatus"><Select allowClear style={{ width: 150 }} placeholder="变更状态" options={[{ label: '处理中', value: 'PROCESSING' }, { label: '已回复', value: 'REPLIED' }]} /></Form.Item>
                    <Form.Item><Button htmlType="submit">提交</Button></Form.Item>
                  </Form>
                </Card>
                <Card size="small" title="回复与结案">
                  <Form
                    form={replyForm}
                    layout="inline"
                    onFinish={async (values) => {
                      await replyFeedback(detail.id, { operatorId, operatorName, contentText: values.contentText, privateReply: !!values.privateReply });
                      msgApi.success('已回复业主');
                      replyForm.resetFields();
                      await openDetail(detail.id);
                      await loadData(page, pageSize);
                    }}
                  >
                    <Form.Item name="contentText" rules={[{ required: true, message: '请输入回复内容' }]}><Input style={{ width: 280 }} placeholder="回复内容" /></Form.Item>
                    <Form.Item name="privateReply" initialValue={false}><Select style={{ width: 120 }} options={[{ label: '公开回复', value: false }, { label: '私密回复', value: true }]} /></Form.Item>
                    <Form.Item><Button htmlType="submit">回复</Button></Form.Item>
                  </Form>
                  <Space style={{ marginTop: 10 }}>
                    <Button
                      onClick={async () => {
                        await closeFeedback(detail.id, { operatorId, operatorName, summaryText: '处理完成' });
                        msgApi.success('已关闭');
                        await openDetail(detail.id);
                        await loadData(page, pageSize);
                      }}
                    >
                      关闭
                    </Button>
                    <Button
                      danger
                      onClick={async () => {
                        await rejectFeedback(detail.id, { operatorId, operatorName, reasonText: '不符合受理范围' });
                        msgApi.success('已驳回');
                        await openDetail(detail.id);
                        await loadData(page, pageSize);
                      }}
                    >
                      驳回
                    </Button>
                  </Space>
                </Card>
              </>
            ) : null}
          </Space>
        )}
      </Drawer>
    </div>
  );
}
