import {
  Alert,
  Button,
  Card,
  Col,
  DatePicker,
  Divider,
  Input,
  Modal,
  Row,
  Space,
  Statistic,
  Table,
  Tabs,
  Typography,
  message,
} from 'antd';
import dayjs, { type Dayjs } from 'dayjs';
import { useEffect, useMemo, useState } from 'react';
import ReactMarkdown from 'react-markdown';
import remarkGfm from 'remark-gfm';
import { aiChat, listAiSummaryRecords, saveAiSummaryRecord } from '../api/ai';
import {
  getDashboardDelivery,
  getDashboardEfficiency,
  getDashboardFunnel,
  getDashboardOverview,
  getDashboardOwnerEngagement,
  getDashboardQuality,
  getDashboardRisk,
  getDashboardStaffBenchmark,
} from '../api/dashboard';
import type {
  DashboardDelivery,
  DashboardEfficiency,
  DashboardFunnel,
  DashboardOverview,
  DashboardOwnerEngagement,
  DashboardQuality,
  DashboardRisk,
  DashboardStaffBenchmarkItem,
  DashboardQuery,
} from '../api/types';
import { buildDashboardAiSummaryPrompt, sanitizeAiSummaryContent } from '../utils/aiSummary';

const { RangePicker } = DatePicker;
const { Text } = Typography;

const EMPTY_OVERVIEW: DashboardOverview = { range: { from: '', to: '' }, kpi: {} };
const EMPTY_EFFICIENCY: DashboardEfficiency = { range: { from: '', to: '' }, summary: {}, statusDistribution: [] };
const EMPTY_QUALITY: DashboardQuality = { range: { from: '', to: '' }, summary: {}, starDistribution: [], tagDistribution: [] };
const EMPTY_OWNER: DashboardOwnerEngagement = { range: { from: '', to: '' }, summary: {}, funnel: [] };
const EMPTY_DELIVERY: DashboardDelivery = { range: { from: '', to: '' }, summary: {}, conversion: {} };
const EMPTY_RISK: DashboardRisk = { range: { from: '', to: '' }, summary: {}, moduleHeatmap: [], highRiskTrend: [], failedLoginTrend: [] };
const EMPTY_FUNNEL: DashboardFunnel = { range: { from: '', to: '' }, workOrderFunnel: [], feedbackFunnel: [] };

export function DataDashboardPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const [loading, setLoading] = useState(false);
  const [range, setRange] = useState<[Dayjs, Dayjs]>([dayjs().subtract(29, 'day').startOf('day'), dayjs().endOf('day')]);
  const [buildingName, setBuildingName] = useState('');
  const [staffName, setStaffName] = useState('');

  const [overview, setOverview] = useState<DashboardOverview>(EMPTY_OVERVIEW);
  const [efficiency, setEfficiency] = useState<DashboardEfficiency>(EMPTY_EFFICIENCY);
  const [quality, setQuality] = useState<DashboardQuality>(EMPTY_QUALITY);
  const [owner, setOwner] = useState<DashboardOwnerEngagement>(EMPTY_OWNER);
  const [delivery, setDelivery] = useState<DashboardDelivery>(EMPTY_DELIVERY);
  const [risk, setRisk] = useState<DashboardRisk>(EMPTY_RISK);
  const [staffRows, setStaffRows] = useState<DashboardStaffBenchmarkItem[]>([]);
  const [funnel, setFunnel] = useState<DashboardFunnel>(EMPTY_FUNNEL);
  const [aiSummaryLoading, setAiSummaryLoading] = useState(false);
  const [aiSummary, setAiSummary] = useState('');
  const [aiSummaryModalOpen, setAiSummaryModalOpen] = useState(false);

  const query = useMemo<DashboardQuery>(
    () => ({
      from: range[0].toISOString(),
      to: range[1].toISOString(),
      buildingName: buildingName.trim() || undefined,
      staffName: staffName.trim() || undefined,
      granularity: 'DAY',
    }),
    [range, buildingName, staffName],
  );

  const load = async () => {
    setLoading(true);
    try {
      const [ov, ef, qu, ow, de, rk, sb, fu] = await Promise.all([
        getDashboardOverview(query),
        getDashboardEfficiency(query),
        getDashboardQuality(query),
        getDashboardOwnerEngagement(query),
        getDashboardDelivery(query),
        getDashboardRisk(query),
        getDashboardStaffBenchmark(query),
        getDashboardFunnel(query),
      ]);
      setOverview(ov);
      setEfficiency(ef);
      setQuality(qu);
      setOwner(ow);
      setDelivery(de);
      setRisk(rk);
      setStaffRows(sb || []);
      setFunnel(fu);
    } catch (error) {
      msgApi.error((error as Error).message || '加载看板数据失败');
    } finally {
      setLoading(false);
    }
  };

  const loadLatestAiSummary = async () => {
    try {
      const result = await listAiSummaryRecords({ moduleCode: 'DASHBOARD', page: 1, size: 1 });
      const latest = result.records?.[0];
      if (latest?.content) setAiSummary(sanitizeAiSummaryContent(latest.content));
    } catch {
      // Ignore history load failure
    }
  };

  const generateAiSummary = async () => {
    setAiSummaryLoading(true);
    try {
      const prompt = buildDashboardAiSummaryPrompt({
        rangeText: `${range[0].format('YYYY-MM-DD HH:mm:ss')} ~ ${range[1].format('YYYY-MM-DD HH:mm:ss')}`,
        buildingName: buildingName.trim() || undefined,
        staffName: staffName.trim() || undefined,
        overview,
        efficiency,
        quality,
        owner,
        delivery,
        risk,
        staffRows,
        funnel,
      });
      const result = await aiChat({
        prompt,
        temperature: 0.2,
        maxTokens: 1600,
      });
      const content = sanitizeAiSummaryContent(result.content || '');
      setAiSummary(content);
      setAiSummaryModalOpen(true);
      await saveAiSummaryRecord({
        moduleCode: 'DASHBOARD',
        moduleName: '数据看板',
        providerCode: result.providerCode,
        modelName: result.modelName,
        prompt,
        content,
        filtersJson: JSON.stringify({
          from: query.from,
          to: query.to,
          buildingName: buildingName.trim() || undefined,
          staffName: staffName.trim() || undefined,
        }),
      });
      msgApi.success(`AI总结已生成并保存（${result.providerCode} / ${result.modelName}）`);
    } catch (error) {
      msgApi.error((error as Error).message || 'AI总结生成失败');
    } finally {
      setAiSummaryLoading(false);
    }
  };

  useEffect(() => {
    void load();
    void loadLatestAiSummary();
  }, []);

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }} className="dashboard-console">
      {contextHolder}
      <Card className="dashboard-toolbar-card">
        <Space wrap>
          <RangePicker
            value={range}
            onChange={(v) => {
              if (v?.[0] && v?.[1]) setRange([v[0].startOf('day'), v[1].endOf('day')]);
            }}
            allowClear={false}
          />
          <Input placeholder="楼栋名称" value={buildingName} onChange={(e) => setBuildingName(e.target.value)} style={{ width: 180 }} />
          <Input placeholder="员工名称" value={staffName} onChange={(e) => setStaffName(e.target.value)} style={{ width: 180 }} />
          <Button type="primary" loading={loading} onClick={() => void load()}>
            查询
          </Button>
          <Button loading={aiSummaryLoading} onClick={() => void generateAiSummary()}>
            AI总结
          </Button>
          <Button onClick={() => setAiSummaryModalOpen(true)} disabled={!aiSummary}>
            查看总结
          </Button>
          <Button onClick={() => setAiSummary('')} disabled={!aiSummary}>
            清空总结
          </Button>
        </Space>
      </Card>

      <Tabs
        className="dashboard-tabs"
        items={[
          {
            key: 'overview',
            label: '总览驾驶舱',
            children: (
              <Space direction="vertical" style={{ width: '100%' }}>
                <Row gutter={16}>
                  <Col xs={24} md={6}><Card><Statistic title="工单总量" value={overview.kpi.workOrderTotal || 0} /></Card></Col>
                  <Col xs={24} md={6}><Card><Statistic title="在途工单" value={overview.kpi.workOrderOpen || 0} /></Card></Col>
                  <Col xs={24} md={6}><Card><Statistic title="反馈总量" value={overview.kpi.feedbackTotal || 0} /></Card></Col>
                  <Col xs={24} md={6}><Card><Statistic title="高风险事件" value={overview.kpi.highRiskCount || 0} /></Card></Col>
                </Row>
                <Row gutter={16}>
                  <Col xs={24} md={6}><Card><Statistic title="DAU" value={overview.kpi.ownerDau || 0} /></Card></Col>
                  <Col xs={24} md={6}><Card><Statistic title="WAU" value={overview.kpi.ownerWau || 0} /></Card></Col>
                  <Col xs={24} md={6}><Card><Statistic title="通知阅读率" value={((overview.kpi.noticeReadRate || 0) * 100).toFixed(2)} suffix="%" /></Card></Col>
                  <Col xs={24} md={6}><Card><Statistic title="登录失败数" value={overview.kpi.failedLoginCount || 0} /></Card></Col>
                </Row>
              </Space>
            ),
          },
          {
            key: 'efficiency',
            label: '效率与质量',
            children: (
              <Space direction="vertical" style={{ width: '100%' }}>
                <Row gutter={16}>
                  <Col xs={24} md={6}><Card><Statistic title="响应P50(分钟)" value={efficiency.summary.responseP50Minutes || 0} /></Card></Col>
                  <Col xs={24} md={6}><Card><Statistic title="响应P90(分钟)" value={efficiency.summary.responseP90Minutes || 0} /></Card></Col>
                  <Col xs={24} md={6}><Card><Statistic title="完结P50(分钟)" value={efficiency.summary.resolveP50Minutes || 0} /></Card></Col>
                  <Col xs={24} md={6}><Card><Statistic title="完结P90(分钟)" value={efficiency.summary.resolveP90Minutes || 0} /></Card></Col>
                </Row>
                <Row gutter={16}>
                  <Col xs={24} md={6}><Card><Statistic title="超时率" value={((efficiency.summary.overtimeRate || 0) * 100).toFixed(2)} suffix="%" /></Card></Col>
                  <Col xs={24} md={6}><Card><Statistic title="重开率" value={((efficiency.summary.reopenRate || 0) * 100).toFixed(2)} suffix="%" /></Card></Col>
                  <Col xs={24} md={6}><Card><Statistic title="申诉率" value={((efficiency.summary.appealRate || 0) * 100).toFixed(2)} suffix="%" /></Card></Col>
                  <Col xs={24} md={6}><Card><Statistic title="15分钟未接单率" value={((efficiency.summary.assignUnclaimed15mRate || 0) * 100).toFixed(2)} suffix="%" /></Card></Col>
                </Row>
                <Card title="工单状态分布">
                  <Table
                    rowKey={(r) => r.status.code}
                    pagination={false}
                    dataSource={efficiency.statusDistribution}
                    columns={[
                      { title: '状态', dataIndex: ['status', 'label'] },
                      { title: '数量', dataIndex: 'count' },
                    ]}
                  />
                </Card>
                <Row gutter={16}>
                  <Col xs={24} md={12}>
                    <Card title="评分分布">
                      <Table
                        rowKey={(r) => String(r.star)}
                        pagination={false}
                        dataSource={quality.starDistribution}
                        columns={[{ title: '星级', dataIndex: 'star' }, { title: '数量', dataIndex: 'count' }]}
                      />
                    </Card>
                  </Col>
                  <Col xs={24} md={12}>
                    <Card title="差评与标签">
                      <Text>差评率：{((quality.summary.badReviewRate || 0) * 100).toFixed(2)}%</Text>
                      <Divider />
                      <Table
                        rowKey={(r) => r.tagName}
                        pagination={false}
                        dataSource={quality.tagDistribution}
                        columns={[{ title: '标签', dataIndex: 'tagName' }, { title: '数量', dataIndex: 'count' }]}
                      />
                    </Card>
                  </Col>
                </Row>
              </Space>
            ),
          },
          {
            key: 'owner-delivery',
            label: '业主反馈',
            children: (
              <Space direction="vertical" style={{ width: '100%' }}>
                <Row gutter={16}>
                  <Col xs={24} md={6}><Card><Statistic title="反馈DAU" value={owner.summary.ownerDau || 0} /></Card></Col>
                  <Col xs={24} md={6}><Card><Statistic title="反馈WAU" value={owner.summary.ownerWau || 0} /></Card></Col>
                  <Col xs={24} md={6}><Card><Statistic title="平均催办次数" value={owner.summary.averageUrgeCount || 0} /></Card></Col>
                  <Col xs={24} md={6}><Card><Statistic title="通知未读规模" value={delivery.summary.unreadUserScale || 0} /></Card></Col>
                </Row>
                <Row gutter={16}>
                  <Col xs={24} md={8}><Card><Statistic title="通知阅读率" value={((delivery.summary.readRate || 0) * 100).toFixed(2)} suffix="%" /></Card></Col>
                  <Col xs={24} md={8}><Card><Statistic title="通知确认率" value={((delivery.summary.ackRate || 0) * 100).toFixed(2)} suffix="%" /></Card></Col>
                  <Col xs={24} md={8}><Card><Statistic title="阅读转工单率(24h)" value={(((delivery.conversion?.readToWorkOrder24hRate || 0) as number) * 100).toFixed(2)} suffix="%" /></Card></Col>
                </Row>
                <Card title="业主反馈漏斗">
                  <Table
                    rowKey={(r) => r.stage}
                    pagination={false}
                    dataSource={owner.funnel}
                    columns={[
                      { title: '阶段', render: (_, row) => row.label || row.stage },
                      { title: '数量', dataIndex: 'count' },
                    ]}
                  />
                </Card>
              </Space>
            ),
          },
          {
            key: 'risk',
            label: '风险与合规',
            children: (
              <Space direction="vertical" style={{ width: '100%' }}>
                <Row gutter={16}>
                  <Col xs={24} md={8}><Card><Statistic title="高风险事件" value={risk.summary.highRiskCount || 0} /></Card></Col>
                  <Col xs={24} md={8}><Card><Statistic title="敏感动作次数" value={risk.summary.sensitiveActionCount || 0} /></Card></Col>
                  <Col xs={24} md={8}><Card><Statistic title="登录失败次数" value={risk.summary.failedLoginCount || 0} /></Card></Col>
                </Row>
                <Card title="模块风险热力图">
                  <Table
                    rowKey={(r) => r.module.code}
                    pagination={false}
                    dataSource={risk.moduleHeatmap}
                    columns={[
                      { title: '模块', dataIndex: ['module', 'label'] },
                      { title: '事件数', dataIndex: 'count' },
                    ]}
                  />
                </Card>
                <Row gutter={16}>
                  <Col xs={24} md={12}>
                    <Card title="高风险趋势">
                      <Table rowKey={(r) => r.bucket} pagination={false} dataSource={risk.highRiskTrend} columns={[{ title: '日期', dataIndex: 'bucket' }, { title: '数量', dataIndex: 'count' }]} />
                    </Card>
                  </Col>
                  <Col xs={24} md={12}>
                    <Card title="登录失败趋势">
                      <Table rowKey={(r) => r.bucket} pagination={false} dataSource={risk.failedLoginTrend} columns={[{ title: '日期', dataIndex: 'bucket' }, { title: '数量', dataIndex: 'count' }]} />
                    </Card>
                  </Col>
                </Row>
              </Space>
            ),
          },
        ]}
      />
      <Modal
        title="AI运营总结"
        open={aiSummaryModalOpen}
        onCancel={() => setAiSummaryModalOpen(false)}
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
        width={960}
      >
        {aiSummary ? (
          <div style={{ maxHeight: '65vh', overflowY: 'auto', overflowX: 'auto' }}>
            <ReactMarkdown remarkPlugins={[remarkGfm]}>{aiSummary}</ReactMarkdown>
          </div>
        ) : (
          <Alert type="info" showIcon message="点击“AI总结”可基于当前筛选自动生成并保存总结。" />
        )}
      </Modal>
    </Space>
  );
}
