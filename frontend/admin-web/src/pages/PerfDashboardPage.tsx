import { Button, Card, Col, InputNumber, Row, Space, Statistic, Table, Tag, message } from 'antd';
import dayjs from 'dayjs';
import { useEffect, useState } from 'react';
import { getPerfOverview, getPerfSlowApis, getPerfSlowSql, getPerfTrends } from '../api/perf';
import type { PerfApiMetric, PerfOverview, PerfSqlMetric, PerfTrendPoint } from '../api/types';

const DEFAULT_OVERVIEW: PerfOverview = {
  from: '',
  to: '',
  totalApiCount: 0,
  failApiCount: 0,
  failRate: 0,
  avgApiCostMs: 0,
  slowApiCount: 0,
  slowSqlCount: 0,
  apiSlowThresholdMs: 800,
  sqlSlowThresholdMs: 300,
};

export function PerfDashboardPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const [loading, setLoading] = useState(false);
  const [hours, setHours] = useState(24);
  const [minutes, setMinutes] = useState(120);
  const [overview, setOverview] = useState<PerfOverview>(DEFAULT_OVERVIEW);
  const [trends, setTrends] = useState<PerfTrendPoint[]>([]);
  const [slowApis, setSlowApis] = useState<PerfApiMetric[]>([]);
  const [slowSql, setSlowSql] = useState<PerfSqlMetric[]>([]);

  const loadAll = async () => {
    setLoading(true);
    try {
      const [overviewRes, trendsRes, slowApiRes, slowSqlRes] = await Promise.all([
        getPerfOverview(hours),
        getPerfTrends(minutes),
        getPerfSlowApis(hours, 50),
        getPerfSlowSql(hours, 50),
      ]);
      setOverview(overviewRes || DEFAULT_OVERVIEW);
      setTrends(trendsRes || []);
      setSlowApis(slowApiRes || []);
      setSlowSql(slowSqlRes || []);
    } catch (error) {
      msgApi.error((error as Error).message || '加载性能看板失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadAll();
  }, []);

  return (
    <div className="page-stack admin-list-console">
      {contextHolder}

      <Card variant="borderless" className="staff-filter-card">
        <Space wrap>
          <InputNumber min={1} max={720} value={hours} addonBefore="统计窗口(小时)" onChange={(v) => setHours(Number(v || 24))} />
          <InputNumber min={10} max={1440} value={minutes} addonBefore="趋势窗口(分钟)" onChange={(v) => setMinutes(Number(v || 120))} />
          <Button type="primary" onClick={() => void loadAll()} loading={loading}>刷新</Button>
        </Space>
      </Card>

      <Row gutter={[16, 16]}>
        <Col xs={24} md={6}><Card><Statistic title="API总请求数" value={overview.totalApiCount} /></Card></Col>
        <Col xs={24} md={6}><Card><Statistic title="失败请求数" value={overview.failApiCount} valueStyle={{ color: '#cf1322' }} /></Card></Col>
        <Col xs={24} md={6}><Card><Statistic title="失败率(%)" value={overview.failRate} precision={2} valueStyle={{ color: overview.failRate > 5 ? '#cf1322' : undefined }} /></Card></Col>
        <Col xs={24} md={6}><Card><Statistic title="平均耗时(ms)" value={overview.avgApiCostMs} precision={2} /></Card></Col>
      </Row>

      <Row gutter={[16, 16]}>
        <Col xs={24} md={6}><Card><Statistic title="慢接口数量" value={overview.slowApiCount} /></Card></Col>
        <Col xs={24} md={6}><Card><Statistic title="慢SQL数量" value={overview.slowSqlCount} /></Card></Col>
        <Col xs={24} md={6}><Card><Statistic title="慢接口阈值(ms)" value={overview.apiSlowThresholdMs} /></Card></Col>
        <Col xs={24} md={6}><Card><Statistic title="慢SQL阈值(ms)" value={overview.sqlSlowThresholdMs} /></Card></Col>
      </Row>

      <Card variant="borderless" title="失败率趋势">
        <Table
          rowKey="bucket"
          size="small"
          loading={loading}
          dataSource={trends}
          pagination={{ pageSize: 20 }}
          columns={[
            { title: '时间桶', dataIndex: 'bucket', width: 180 },
            { title: '请求数', dataIndex: 'totalCount', width: 120 },
            { title: '失败数', dataIndex: 'failCount', width: 120 },
            {
              title: '失败率',
              dataIndex: 'failRate',
              width: 120,
              render: (v: number) => <Tag color={v > 5 ? 'error' : 'success'}>{v.toFixed(2)}%</Tag>,
            },
            { title: '平均耗时(ms)', dataIndex: 'avgCostMs', width: 140 },
          ]}
        />
      </Card>

      <Card variant="borderless" title="慢接口 Top">
        <Table
          rowKey="id"
          size="small"
          loading={loading}
          dataSource={slowApis}
          pagination={{ pageSize: 10 }}
          scroll={{ x: 1200 }}
          columns={[
            { title: '时间', dataIndex: 'createdAt', width: 180, render: (v: string) => dayjs(v).format('YYYY-MM-DD HH:mm:ss') },
            { title: '路径', dataIndex: 'requestPath', width: 360 },
            { title: '方法', dataIndex: 'requestMethod', width: 90 },
            { title: '状态码', dataIndex: 'statusCode', width: 90 },
            { title: '耗时(ms)', dataIndex: 'durationMs', width: 110 },
            { title: '操作人ID', dataIndex: 'operatorId', width: 110, render: (v?: number) => v || '-' },
            { title: '错误', dataIndex: 'errorMessage', ellipsis: true, render: (v?: string) => v || '-' },
          ]}
        />
      </Card>

      <Card variant="borderless" title="慢SQL Top">
        <Table
          rowKey="id"
          size="small"
          loading={loading}
          dataSource={slowSql}
          pagination={{ pageSize: 10 }}
          scroll={{ x: 1200 }}
          columns={[
            { title: '时间', dataIndex: 'createdAt', width: 180, render: (v: string) => dayjs(v).format('YYYY-MM-DD HH:mm:ss') },
            { title: 'SQL类型', dataIndex: 'sqlType', width: 100 },
            { title: '耗时(ms)', dataIndex: 'elapsedMs', width: 110 },
            { title: '调用路径', dataIndex: 'requestPath', width: 260, render: (v?: string) => v || '-' },
            { title: '模板', dataIndex: 'sqlTemplate', ellipsis: true },
          ]}
        />
      </Card>
    </div>
  );
}
