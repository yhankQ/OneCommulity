import {
  Button,
  Card,
  DatePicker,
  Form,
  Input,
  InputNumber,
  Modal,
  Select,
  Space,
  Statistic,
  Table,
  Tabs,
  Tag,
  message,
} from 'antd';
import dayjs, { Dayjs } from 'dayjs';
import { useEffect, useMemo, useRef, useState } from 'react';
import {
  adminActivateRevenueContract,
  adminDeleteRevenueProject,
  adminDeleteRevenueResourcePoint,
  adminListRevenueContracts,
  adminListRevenueProjects,
  adminListRevenueReceipts,
  adminListRevenueReceivables,
  adminListRevenueResourcePoints,
  adminRevenueStatsByBusiness,
  adminRevenueStatsOverview,
  adminRevenueStatsProjectRanking,
  adminRevenueStatsTrend,
  adminSaveRevenueContract,
  adminSaveRevenueProject,
  adminSaveRevenueReceipt,
  adminSaveRevenueResourcePoint,
  adminTerminateRevenueContract,
} from '../api/revenueOps';
import { DetailActionBar } from '../components/DetailActionBar';
import type {
  RevenueContractItem,
  RevenueProjectItem,
  RevenueReceivableItem,
  RevenueReceiptItem,
  RevenueResourcePointItem,
  RevenueStatsByBusiness,
  RevenueStatsOverview,
  RevenueStatsProjectRank,
  RevenueStatsTrend,
} from '../api/types';
import { usePageDraft } from '../hooks/usePageDraft';
import { readSession } from '../session';

type ContractFormValues = {
  contractNo: string;
  partyName: string;
  businessType: string;
  projectId: number;
  resourcePointId?: number;
  period: [Dayjs, Dayjs];
  billingCycle: string;
  amountRule: string;
  amountValue: number;
  remark?: string;
};

const RECEIPT_MONTH_OPTIONS = Array.from({ length: 12 }).map((_, index) => ({
  label: `${index + 1}月`,
  value: index + 1,
}));

const RECEIPT_PAY_METHOD_OPTIONS = [
  { label: '银联', value: 'UNIONPAY' },
  { label: '支付宝', value: 'ALIPAY' },
  { label: '微信', value: 'WECHAT_PAY' },
  { label: '银行转账', value: 'BANK_TRANSFER' },
  { label: '现金', value: 'CASH' },
  { label: '其他', value: 'OTHER' },
];

const RECEIPT_PAY_METHOD_LABEL_MAP: Record<string, string> = {
  UNIONPAY: '银联',
  ALIPAY: '支付宝',
  WECHAT_PAY: '微信',
  BANK_TRANSFER: '银行转账',
  CASH: '现金',
  OTHER: '其他',
  银联: '银联',
  支付宝: '支付宝',
  微信: '微信',
  银行转账: '银行转账',
  现金: '现金',
  其他: '其他',
};

function formatDateTime(value?: string): string {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-';
}

function businessTypeLabel(value?: string): string {
  if (value === 'ADVERTISING') return '广告位';
  if (value === 'VENUE_RENT') return '场地租赁';
  return value || '-';
}

function payMethodLabel(value?: string): string {
  if (!value) return '-';
  return RECEIPT_PAY_METHOD_LABEL_MAP[value] || value;
}

export function RevenueOpsPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const [loading, setLoading] = useState(false);
  const [projects, setProjects] = useState<RevenueProjectItem[]>([]);
  const [points, setPoints] = useState<RevenueResourcePointItem[]>([]);
  const [contracts, setContracts] = useState<RevenueContractItem[]>([]);
  const [receivables, setReceivables] = useState<RevenueReceivableItem[]>([]);
  const [receipts, setReceipts] = useState<RevenueReceiptItem[]>([]);

  const [overview, setOverview] = useState<RevenueStatsOverview | null>(null);
  const [trend, setTrend] = useState<RevenueStatsTrend | null>(null);
  const [byBusiness, setByBusiness] = useState<RevenueStatsByBusiness | null>(null);
  const [ranking, setRanking] = useState<RevenueStatsProjectRank | null>(null);

  const [statsYear, setStatsYear] = useState<number>(dayjs().year());
  const [statsMonth, setStatsMonth] = useState<number | undefined>(dayjs().month() + 1);
  const [statsGranularity, setStatsGranularity] = useState<'MONTH' | 'YEAR'>('MONTH');
  const [statsBusinessType, setStatsBusinessType] = useState<string | undefined>(undefined);
  const [statsProjectId, setStatsProjectId] = useState<number | undefined>(undefined);
  const [statsArea, setStatsArea] = useState('');

  const [projectModalOpen, setProjectModalOpen] = useState(false);
  const [pointModalOpen, setPointModalOpen] = useState(false);
  const [contractModalOpen, setContractModalOpen] = useState(false);
  const [receiptModalOpen, setReceiptModalOpen] = useState(false);
  const [activeTab, setActiveTab] = useState('project');
  const [editingProject, setEditingProject] = useState<RevenueProjectItem | null>(null);
  const [editingPoint, setEditingPoint] = useState<RevenueResourcePointItem | null>(null);
  const [editingContract, setEditingContract] = useState<RevenueContractItem | null>(null);
  const [projectForm] = Form.useForm();
  const [pointForm] = Form.useForm();
  const [contractForm] = Form.useForm<ContractFormValues>();
  const [receiptForm] = Form.useForm();
  const session = readSession();
  const contractDraftTimerRef = useRef<number | null>(null);
  const { saveDraft, restoreDraft, clearDraft } = usePageDraft<Record<string, unknown>>({
    userId: session?.userId,
    pageKey: 'revenue-ops',
    formKey: 'contract-form',
  });

  const projectMap = useMemo(() => new Map(projects.map((item) => [item.id, item])), [projects]);
  const pointMap = useMemo(() => new Map(points.map((item) => [item.id, item])), [points]);
  const contractMap = useMemo(() => new Map(contracts.map((item) => [item.id, item])), [contracts]);
  const receiptYearOptions = useMemo(() => {
    const currentYear = dayjs().year();
    return Array.from({ length: 21 }).map((_, index) => {
      const year = currentYear - 10 + index;
      return {
        label: `${year}年`,
        value: year,
      };
    });
  }, []);

  const loadBaseData = async () => {
    const [projectRes, pointRes, contractRes, receivableRes, receiptRes] = await Promise.all([
      adminListRevenueProjects({ page: 0, size: 200 }),
      adminListRevenueResourcePoints({ page: 0, size: 200 }),
      adminListRevenueContracts({ page: 0, size: 200 }),
      adminListRevenueReceivables({ year: statsYear, month: statsMonth, page: 0, size: 200 }),
      adminListRevenueReceipts({ year: statsYear, month: statsMonth, page: 0, size: 200 }),
    ]);
    setProjects(projectRes.content || []);
    setPoints(pointRes.content || []);
    setContracts(contractRes.content || []);
    setReceivables(receivableRes.content || []);
    setReceipts(receiptRes.content || []);
  };

  const loadStats = async () => {
    const params = {
      year: statsYear,
      month: statsMonth,
      businessType: statsBusinessType,
      projectId: statsProjectId,
      area: statsArea || undefined,
      caliber: 'RECEIVED',
    };
    const [overviewRes, trendRes, byBusinessRes, rankingRes] = await Promise.all([
      adminRevenueStatsOverview(params),
      adminRevenueStatsTrend({ ...params, granularity: statsGranularity }),
      adminRevenueStatsByBusiness(params),
      adminRevenueStatsProjectRanking({ ...params, topN: 10 }),
    ]);
    setOverview(overviewRes);
    setTrend(trendRes);
    setByBusiness(byBusinessRes);
    setRanking(rankingRes);
  };

  const loadAll = async () => {
    setLoading(true);
    try {
      await Promise.all([loadBaseData(), loadStats()]);
    } catch (error) {
      msgApi.error((error as Error).message || '加载经营增收数据失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadAll();
  }, []);

  useEffect(() => {
    if (!contractModalOpen) return;
    if (contractDraftTimerRef.current) window.clearTimeout(contractDraftTimerRef.current);
    contractDraftTimerRef.current = window.setTimeout(() => {
      saveDraft(contractForm.getFieldsValue(true));
    }, 3000);
    return () => {
      if (contractDraftTimerRef.current) window.clearTimeout(contractDraftTimerRef.current);
    };
  }, [contractModalOpen, contractForm, saveDraft]);

  useEffect(() => {
    const handler = (event: Event) => {
      const custom = event as CustomEvent<{ pageKey?: string; targetId?: number }>;
      if (custom.detail?.pageKey !== 'revenue-ops' || !custom.detail?.targetId) return;
      const targetId = custom.detail.targetId as number;
      setActiveTab('contract');
      const target = contracts.find((item) => item.id === targetId);
      if (target) {
        openContractModal(target);
      } else {
        msgApi.info('合同列表已切换，请在合同管理中查看目标合同');
      }
    };
    window.addEventListener('oc-admin-open-target', handler as EventListener);
    return () => window.removeEventListener('oc-admin-open-target', handler as EventListener);
  }, [contracts]);

  const projectColumns = [
    { title: '项目名称', dataIndex: 'projectName', width: 160 },
    { title: '业务类型', dataIndex: 'businessType', width: 110, render: (v: string) => businessTypeLabel(v) },
    { title: '楼栋', dataIndex: 'buildingName', width: 100, render: (v?: string) => v || '-' },
    { title: '区域', dataIndex: 'areaName', width: 100, render: (v?: string) => v || '-' },
    {
      title: '状态',
      dataIndex: 'status',
      width: 90,
      render: (v: string) => (v === 'ENABLED' ? <Tag color="success">启用</Tag> : <Tag>停用</Tag>),
    },
    { title: '备注', dataIndex: 'remark', render: (v?: string) => v || '-' },
    {
      title: '操作',
      width: 140,
      render: (_: unknown, row: RevenueProjectItem) => (
        <Space size={6}>
          <Button size="small" onClick={() => openProjectModal(row)}>编辑</Button>
          <Button size="small" danger onClick={() => void handleDeleteProject(row.id)}>删除</Button>
        </Space>
      ),
    },
  ];

  const pointColumns = [
    { title: '点位编码', dataIndex: 'pointCode', width: 130 },
    { title: '点位名称', dataIndex: 'pointName', width: 150, render: (v?: string) => v || '-' },
    { title: '所属项目', dataIndex: 'projectId', width: 140, render: (id: number) => projectMap.get(id)?.projectName || `#${id}` },
    { title: '位置', dataIndex: 'locationText', width: 180, render: (v?: string) => v || '-' },
    { title: '规格', dataIndex: 'specText', width: 150, render: (v?: string) => v || '-' },
    { title: '单价', dataIndex: 'unitPrice', width: 100, render: (v?: number) => (v == null ? '-' : v) },
    { title: '可租状态', dataIndex: 'rentableStatus', width: 100 },
    {
      title: '操作',
      width: 140,
      render: (_: unknown, row: RevenueResourcePointItem) => (
        <Space size={6}>
          <Button size="small" onClick={() => openPointModal(row)}>编辑</Button>
          <Button size="small" danger onClick={() => void handleDeletePoint(row.id)}>删除</Button>
        </Space>
      ),
    },
  ];

  const contractColumns = [
    { title: '合同编号', dataIndex: 'contractNo', width: 150 },
    { title: '甲方', dataIndex: 'partyName', width: 140 },
    { title: '业务类型', dataIndex: 'businessType', width: 110, render: (v: string) => businessTypeLabel(v) },
    { title: '项目', dataIndex: 'projectId', width: 150, render: (id: number) => projectMap.get(id)?.projectName || `#${id}` },
    { title: '点位', dataIndex: 'resourcePointId', width: 150, render: (id?: number) => (id ? pointMap.get(id)?.pointCode || `#${id}` : '-') },
    { title: '合同周期', width: 210, render: (_: unknown, row: RevenueContractItem) => `${row.startDate} ~ ${row.endDate}` },
    { title: '计费周期', dataIndex: 'billingCycle', width: 90 },
    { title: '金额', dataIndex: 'amountValue', width: 100 },
    { title: '状态', dataIndex: 'status', width: 90 },
    {
      title: '操作',
      width: 230,
      render: (_: unknown, row: RevenueContractItem) => (
        <Space size={6}>
          <Button size="small" disabled={row.status !== 'DRAFT'} onClick={() => openContractModal(row)}>编辑</Button>
          <Button size="small" type="primary" disabled={row.status !== 'DRAFT'} onClick={() => void handleActivateContract(row.id)}>生效</Button>
          <Button size="small" danger disabled={row.status !== 'ACTIVE'} onClick={() => void handleTerminateContract(row.id)}>终止</Button>
        </Space>
      ),
    },
  ];

  const receivableColumns = [
    { title: '账期', width: 110, render: (_: unknown, row: RevenueReceivableItem) => `${row.periodYear}-${String(row.periodMonth).padStart(2, '0')}` },
    { title: '合同', dataIndex: 'contractId', width: 150, render: (id: number) => contractMap.get(id)?.contractNo || `#${id}` },
    { title: '项目', dataIndex: 'projectId', width: 150, render: (id: number) => projectMap.get(id)?.projectName || `#${id}` },
    { title: '应收(元)', dataIndex: 'receivableAmount', width: 110 },
    { title: '实收(元)', dataIndex: 'receivedAmount', width: 110 },
    { title: '状态', dataIndex: 'status', width: 90 },
    { title: '到期日', dataIndex: 'dueDate', width: 120, render: (v?: string) => v || '-' },
  ];

  const receiptColumns = [
    { title: '到账时间', dataIndex: 'receiptDate', width: 170, render: (v?: string) => formatDateTime(v) },
    { title: '账期', width: 110, render: (_: unknown, row: RevenueReceiptItem) => `${row.periodYear}-${String(row.periodMonth).padStart(2, '0')}` },
    { title: '合同', dataIndex: 'contractId', width: 150, render: (id: number) => contractMap.get(id)?.contractNo || `#${id}` },
    { title: '项目', dataIndex: 'projectId', width: 150, render: (id: number) => projectMap.get(id)?.projectName || `#${id}` },
    { title: '金额(元)', dataIndex: 'amount', width: 110 },
    { title: '收款方式', dataIndex: 'payMethod', width: 120, render: (v?: string) => payMethodLabel(v) },
    { title: '凭证号', dataIndex: 'voucherNo', width: 120, render: (v?: string) => v || '-' },
    { title: '备注', dataIndex: 'remark', render: (v?: string) => v || '-' },
  ];

  const trendColumns = [
    { title: '周期', dataIndex: 'label', width: 140 },
    { title: '实收金额(元)', dataIndex: 'receivedAmount', width: 180 },
  ];

  const byBusinessColumns = [
    { title: '业务类型', dataIndex: 'businessLabel', width: 140 },
    { title: '实收金额(元)', dataIndex: 'receivedAmount', width: 150 },
    { title: '占比(%)', dataIndex: 'ratio', width: 120 },
  ];

  const rankingColumns = [
    { title: '排名', dataIndex: 'rank', width: 80 },
    { title: '项目名称', dataIndex: 'projectName', width: 180 },
    { title: '区域', dataIndex: 'areaName', width: 120, render: (v?: string) => v || '-' },
    { title: '楼栋', dataIndex: 'buildingName', width: 120, render: (v?: string) => v || '-' },
    { title: '实收金额(元)', dataIndex: 'receivedAmount', width: 150 },
  ];

  function openProjectModal(row?: RevenueProjectItem) {
    setEditingProject(row || null);
    if (!row) {
      projectForm.resetFields();
      projectForm.setFieldsValue({ businessType: 'ADVERTISING', status: 'ENABLED' });
    } else {
      projectForm.setFieldsValue(row);
    }
    setProjectModalOpen(true);
  }

  function openPointModal(row?: RevenueResourcePointItem) {
    setEditingPoint(row || null);
    if (!row) {
      pointForm.resetFields();
      pointForm.setFieldsValue({ status: 'ENABLED', rentableStatus: 'AVAILABLE' });
    } else {
      pointForm.setFieldsValue(row);
    }
    setPointModalOpen(true);
  }

  function openContractModal(row?: RevenueContractItem) {
    setEditingContract(row || null);
    if (!row) {
      contractForm.resetFields();
      contractForm.setFieldsValue({ businessType: 'ADVERTISING', billingCycle: 'MONTH', amountRule: 'FIXED' });
      const restored = restoreDraft();
      if (restored) contractForm.setFieldsValue(restored as object);
    } else {
      contractForm.setFieldsValue({
        ...row,
        period: [dayjs(row.startDate), dayjs(row.endDate)],
      });
    }
    setContractModalOpen(true);
  }

  async function handleDeleteProject(id: number) {
    try {
      await adminDeleteRevenueProject(id);
      msgApi.success('项目已删除');
      await loadBaseData();
    } catch (error) {
      msgApi.error((error as Error).message || '删除失败');
    }
  }

  async function handleDeletePoint(id: number) {
    try {
      await adminDeleteRevenueResourcePoint(id);
      msgApi.success('点位已删除');
      await loadBaseData();
    } catch (error) {
      msgApi.error((error as Error).message || '删除失败');
    }
  }

  async function handleActivateContract(id: number) {
    try {
      await adminActivateRevenueContract(id);
      msgApi.success('合同已生效，并生成应收计划');
      await loadBaseData();
    } catch (error) {
      msgApi.error((error as Error).message || '操作失败');
    }
  }

  async function handleTerminateContract(id: number) {
    try {
      await adminTerminateRevenueContract(id);
      msgApi.success('合同已终止');
      await loadBaseData();
    } catch (error) {
      msgApi.error((error as Error).message || '操作失败');
    }
  }

  return (
    <div className="page-stack admin-list-console revenue-ops-console">
      {contextHolder}

      <Tabs
        activeKey={activeTab}
        onChange={setActiveTab}
        items={[
          {
            key: 'project',
            label: '经营项目',
            children: (
              <Space direction="vertical" style={{ width: '100%' }} size={12}>
                <Card variant="borderless" title="项目管理" extra={<Button type="primary" onClick={() => openProjectModal()}>新增项目</Button>}>
                  <Table rowKey="id" loading={loading} columns={projectColumns} dataSource={projects} pagination={false} />
                </Card>
                <Card variant="borderless" title="资源点位" extra={<Button type="primary" onClick={() => openPointModal()}>新增点位</Button>}>
                  <Table rowKey="id" loading={loading} columns={pointColumns} dataSource={points} pagination={false} />
                </Card>
              </Space>
            ),
          },
          {
            key: 'contract',
            label: '合同管理',
            children: (
              <Card variant="borderless" title="广告/场地合同" extra={<Button type="primary" onClick={() => openContractModal()}>新增合同</Button>}>
                <Table rowKey="id" loading={loading} columns={contractColumns} dataSource={contracts} pagination={false} />
              </Card>
            ),
          },
          {
            key: 'ledger',
            label: '收款台账',
            children: (
              <Space direction="vertical" style={{ width: '100%' }} size={12}>
                <Card variant="borderless" title="应收计划">
                  <Table rowKey="id" loading={loading} columns={receivableColumns} dataSource={receivables} pagination={false} />
                </Card>
                <Card
                  variant="borderless"
                  title="实收流水"
                  extra={(
                    <Button
                      type="primary"
                      onClick={() => {
                        receiptForm.resetFields();
                        receiptForm.setFieldsValue({
                          periodYear: dayjs().year(),
                          periodMonth: dayjs().month() + 1,
                          payMethod: 'WECHAT_PAY',
                        });
                        setReceiptModalOpen(true);
                      }}
                    >
                      登记实收
                    </Button>
                  )}
                >
                  <Table rowKey="id" loading={loading} columns={receiptColumns} dataSource={receipts} pagination={false} />
                </Card>
              </Space>
            ),
          },
          {
            key: 'stats',
            label: '收益统计',
            children: (
              <Space direction="vertical" style={{ width: '100%' }} size={12}>
                <Card variant="borderless" className="staff-filter-card">
                  <Space wrap>
                    <InputNumber value={statsYear} min={2020} max={2099} onChange={(v) => setStatsYear(Number(v || dayjs().year()))} addonBefore="年份" />
                    <Select
                      allowClear
                      placeholder="月份(可选)"
                      value={statsMonth}
                      style={{ width: 140 }}
                      options={Array.from({ length: 12 }).map((_, i) => ({ label: `${i + 1}月`, value: i + 1 }))}
                      onChange={(v) => setStatsMonth(v)}
                    />
                    <Select
                      value={statsGranularity}
                      style={{ width: 130 }}
                      options={[{ label: '按月趋势', value: 'MONTH' }, { label: '按年趋势', value: 'YEAR' }]}
                      onChange={(v) => setStatsGranularity(v)}
                    />
                    <Select
                      allowClear
                      placeholder="业务类型"
                      value={statsBusinessType}
                      style={{ width: 130 }}
                      options={[{ label: '广告位', value: 'ADVERTISING' }, { label: '场地租赁', value: 'VENUE_RENT' }]}
                      onChange={(v) => setStatsBusinessType(v)}
                    />
                    <Select
                      allowClear
                      placeholder="项目"
                      value={statsProjectId}
                      style={{ width: 200 }}
                      options={projects.map((item) => ({ label: item.projectName, value: item.id }))}
                      onChange={(v) => setStatsProjectId(v)}
                    />
                    <Input
                      allowClear
                      placeholder="区域"
                      style={{ width: 160 }}
                      value={statsArea}
                      onChange={(event) => setStatsArea(event.target.value)}
                    />
                    <Button type="primary" onClick={() => void loadStats()} loading={loading}>刷新统计</Button>
                  </Space>
                </Card>

                <Card variant="borderless">
                  <Space size={20} wrap>
                    <Statistic title="本期实收(元)" value={overview?.currentPeriodReceived || 0} precision={2} />
                    <Statistic title="本年累计实收(元)" value={overview?.yearAccumulatedReceived || 0} precision={2} />
                    <Statistic title="同比(%)" value={overview?.yoyRate ?? 0} precision={2} />
                    <Statistic title="环比(%)" value={overview?.momRate ?? 0} precision={2} />
                  </Space>
                </Card>

                <Card variant="borderless" title="趋势">
                  <Table rowKey="label" loading={loading} columns={trendColumns} dataSource={trend?.items || []} pagination={false} />
                </Card>
                <Card variant="borderless" title="业务占比">
                  <Table rowKey="businessType" loading={loading} columns={byBusinessColumns} dataSource={byBusiness?.items || []} pagination={false} />
                </Card>
                <Card variant="borderless" title="项目收益 Top N">
                  <Table rowKey="projectId" loading={loading} columns={rankingColumns} dataSource={ranking?.items || []} pagination={false} />
                </Card>
              </Space>
            ),
          },
        ]}
      />

      <Modal
        title={editingProject ? '编辑项目' : '新增项目'}
        open={projectModalOpen}
        onCancel={() => setProjectModalOpen(false)}
        onOk={() => projectForm.submit()}
      >
        <Form
          form={projectForm}
          layout="vertical"
          onFinish={async (values) => {
            await adminSaveRevenueProject({ id: editingProject?.id, ...values });
            msgApi.success('项目保存成功');
            setProjectModalOpen(false);
            await loadBaseData();
          }}
        >
          <Form.Item name="projectName" label="项目名称" rules={[{ required: true, message: '请输入项目名称' }]}><Input /></Form.Item>
          <Form.Item name="businessType" label="业务类型" rules={[{ required: true, message: '请选择业务类型' }]}>
            <Select options={[{ label: '广告位', value: 'ADVERTISING' }, { label: '场地租赁', value: 'VENUE_RENT' }]} />
          </Form.Item>
          <Form.Item name="buildingName" label="所属楼栋"><Input /></Form.Item>
          <Form.Item name="areaName" label="所属区域"><Input /></Form.Item>
          <Form.Item name="status" label="状态"><Select options={[{ label: '启用', value: 'ENABLED' }, { label: '停用', value: 'DISABLED' }]} /></Form.Item>
          <Form.Item name="remark" label="备注"><Input.TextArea rows={3} /></Form.Item>
        </Form>
      </Modal>

      <Modal
        title={editingPoint ? '编辑点位' : '新增点位'}
        open={pointModalOpen}
        onCancel={() => setPointModalOpen(false)}
        onOk={() => pointForm.submit()}
      >
        <Form
          form={pointForm}
          layout="vertical"
          onFinish={async (values) => {
            await adminSaveRevenueResourcePoint({ id: editingPoint?.id, ...values });
            msgApi.success('点位保存成功');
            setPointModalOpen(false);
            await loadBaseData();
          }}
        >
          <Form.Item name="projectId" label="所属项目" rules={[{ required: true, message: '请选择项目' }]}>
            <Select options={projects.map((item) => ({ label: item.projectName, value: item.id }))} />
          </Form.Item>
          <Form.Item name="pointCode" label="点位编码" rules={[{ required: true, message: '请输入点位编码' }]}><Input /></Form.Item>
          <Form.Item name="pointName" label="点位名称"><Input /></Form.Item>
          <Form.Item name="locationText" label="位置"><Input /></Form.Item>
          <Form.Item name="specText" label="规格"><Input /></Form.Item>
          <Form.Item name="unitPrice" label="单价"><InputNumber min={0} precision={2} style={{ width: '100%' }} /></Form.Item>
          <Form.Item name="pricingStrategy" label="单价策略"><Input /></Form.Item>
          <Form.Item name="rentableStatus" label="可租状态"><Select options={[{ label: '空闲', value: 'AVAILABLE' }, { label: '已租', value: 'RENTED' }, { label: '停用', value: 'DISABLED' }]} /></Form.Item>
          <Form.Item name="status" label="状态"><Select options={[{ label: '启用', value: 'ENABLED' }, { label: '停用', value: 'DISABLED' }]} /></Form.Item>
        </Form>
      </Modal>

      <Modal
        title={editingContract ? '编辑合同' : '新增合同'}
        open={contractModalOpen}
        onCancel={() => setContractModalOpen(false)}
        onOk={() => contractForm.submit()}
      >
        {editingContract ? (
          <DetailActionBar
            targetId={editingContract.id}
            onEdit={() => {}}
            onFlow={() => {
              if (editingContract.status === 'DRAFT') {
                void handleActivateContract(editingContract.id);
              } else if (editingContract.status === 'ACTIVE') {
                void handleTerminateContract(editingContract.id);
              }
            }}
            onExport={() => msgApi.info('合同导出请使用列表导出')}
            onViewLogs={() => msgApi.info('合同状态可在合同列表查看')}
          />
        ) : null}
        <Form
          form={contractForm}
          layout="vertical"
          onFinish={async (values) => {
            await adminSaveRevenueContract({
              id: editingContract?.id,
              contractNo: values.contractNo,
              partyName: values.partyName,
              businessType: values.businessType,
              projectId: values.projectId,
              resourcePointId: values.resourcePointId,
              startDate: values.period[0].format('YYYY-MM-DD'),
              endDate: values.period[1].format('YYYY-MM-DD'),
              billingCycle: values.billingCycle,
              amountRule: values.amountRule,
              amountValue: Number(values.amountValue),
              remark: values.remark,
            });
            msgApi.success('合同保存成功');
            setContractModalOpen(false);
            clearDraft();
            await loadBaseData();
          }}
        >
          <Form.Item name="contractNo" label="合同编号" rules={[{ required: true, message: '请输入合同编号' }]}><Input /></Form.Item>
          <Form.Item name="partyName" label="甲方" rules={[{ required: true, message: '请输入甲方' }]}><Input /></Form.Item>
          <Form.Item name="businessType" label="业务类型" rules={[{ required: true, message: '请选择业务类型' }]}>
            <Select options={[{ label: '广告位', value: 'ADVERTISING' }, { label: '场地租赁', value: 'VENUE_RENT' }]} />
          </Form.Item>
          <Form.Item name="projectId" label="项目" rules={[{ required: true, message: '请选择项目' }]}>
            <Select options={projects.map((item) => ({ label: item.projectName, value: item.id }))} />
          </Form.Item>
          <Form.Item name="resourcePointId" label="点位(可选)">
            <Select allowClear options={points.map((item) => ({ label: `${item.pointCode} ${item.pointName || ''}`.trim(), value: item.id }))} />
          </Form.Item>
          <Form.Item name="period" label="合同周期" rules={[{ required: true, message: '请选择合同周期' }]}>
            <DatePicker.RangePicker style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="billingCycle" label="计费周期"><Select options={[{ label: '月', value: 'MONTH' }, { label: '季', value: 'QUARTER' }]} /></Form.Item>
          <Form.Item name="amountRule" label="金额规则"><Select options={[{ label: '固定', value: 'FIXED' }, { label: '浮动', value: 'FLOAT' }]} /></Form.Item>
          <Form.Item name="amountValue" label="金额" rules={[{ required: true, message: '请输入金额' }]}><InputNumber min={0} precision={2} style={{ width: '100%' }} /></Form.Item>
          <Form.Item name="remark" label="备注"><Input.TextArea rows={3} /></Form.Item>
        </Form>
      </Modal>

      <Modal
        title="登记实收"
        open={receiptModalOpen}
        onCancel={() => setReceiptModalOpen(false)}
        onOk={() => receiptForm.submit()}
      >
        <Form
          form={receiptForm}
          layout="vertical"
          onFinish={async (values) => {
            await adminSaveRevenueReceipt({
              contractId: values.contractId,
              receivableId: values.receivableId,
              periodYear: values.periodYear,
              periodMonth: values.periodMonth,
              receiptDate: values.receiptDate ? dayjs(values.receiptDate).toISOString() : undefined,
              amount: Number(values.amount),
              payMethod: values.payMethod,
              voucherNo: values.voucherNo,
              remark: values.remark,
            });
            msgApi.success('实收登记成功');
            setReceiptModalOpen(false);
            await loadBaseData();
            await loadStats();
          }}
        >
          <Form.Item name="contractId" label="合同" rules={[{ required: true, message: '请选择合同' }]}>
            <Select options={contracts.map((item) => ({ label: `${item.contractNo} - ${item.partyName}`, value: item.id }))} />
          </Form.Item>
          <Form.Item name="receivableId" label="应收计划(可选)">
            <Select allowClear options={receivables.map((item) => ({ label: `${contractMap.get(item.contractId)?.contractNo || item.contractId} / ${item.periodYear}-${item.periodMonth}`, value: item.id }))} />
          </Form.Item>
          <Form.Item name="periodYear" label="归属年份">
            <Select
              allowClear
              placeholder="请选择归属年份"
              options={receiptYearOptions}
            />
          </Form.Item>
          <Form.Item name="periodMonth" label="归属月份">
            <Select
              allowClear
              placeholder="请选择归属月份"
              options={RECEIPT_MONTH_OPTIONS}
            />
          </Form.Item>
          <Form.Item name="receiptDate" label="到账时间"><DatePicker showTime style={{ width: '100%' }} /></Form.Item>
          <Form.Item name="amount" label="实收金额(元)" rules={[{ required: true, message: '请输入金额' }]}><InputNumber min={0.01} precision={2} style={{ width: '100%' }} /></Form.Item>
          <Form.Item name="payMethod" label="收款方式">
            <Select
              allowClear
              placeholder="请选择收款方式"
              options={RECEIPT_PAY_METHOD_OPTIONS}
            />
          </Form.Item>
          <Form.Item name="voucherNo" label="凭证号"><Input /></Form.Item>
          <Form.Item name="remark" label="备注"><Input.TextArea rows={3} /></Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
