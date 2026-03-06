import { Button, Card, DatePicker, Input, Space, Statistic, Table, Tabs, message } from 'antd';
import dayjs from 'dayjs';
import { useEffect, useMemo, useState } from 'react';
import { getStaffRatingRanking, getWorkOrderRatingSummary } from '../api/workOrder';
import type { StaffRatingRankItem, WorkOrderRatingSummary } from '../api/types';
import { exportRowsToExcel } from '../utils/excel';
import { EvalTagManagementPage } from './EvalTagManagementPage';

const { RangePicker } = DatePicker;

export function ServiceRatingPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const [loading, setLoading] = useState(false);
  const [department, setDepartment] = useState('');
  const [range, setRange] = useState<[dayjs.Dayjs, dayjs.Dayjs] | null>(null);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(20);
  const [total, setTotal] = useState(0);
  const [rows, setRows] = useState<StaffRatingRankItem[]>([]);
  const [summary, setSummary] = useState<WorkOrderRatingSummary>({
    evaluationCount: 0,
    positiveCount: 0,
    positiveRate: 0,
    averageStar: 0,
  });

  const from = range?.[0]?.startOf('day').toISOString();
  const to = range?.[1]?.endOf('day').toISOString();

  const load = async () => {
    setLoading(true);
    try {
      const [ranking, summaryData] = await Promise.all([
        getStaffRatingRanking({
          from,
          to,
          department: department || undefined,
          page: page - 1,
          size: pageSize,
        }),
        getWorkOrderRatingSummary({ from, to }),
      ]);
      setRows(ranking.content || []);
      setTotal(ranking.totalElements || 0);
      setSummary(summaryData);
    } catch {
      msgApi.error('加载评分榜失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, [page, pageSize]);

  const columns = useMemo(
    () => [
      { title: '排名', dataIndex: 'rank', width: 80 },
      { title: '员工', dataIndex: 'staffName', width: 140 },
      { title: '部门', dataIndex: 'department', width: 140, render: (v: string) => v || '-' },
      { title: '评价数', dataIndex: 'evaluationCount', width: 100 },
      { title: '好评率', dataIndex: 'positiveRate', width: 110, render: (v: number) => `${(v * 100).toFixed(1)}%` },
      { title: '平均分', dataIndex: 'averageStar', width: 100 },
      { title: '加权分', dataIndex: 'weightedScore', width: 110 },
    ],
    [],
  );

  const exportExcel = () => {
    const header = ['排名', '员工', '部门', '评价数', '好评率', '平均分', '加权分'];
    const rowsData = rows.map((r) => [
      r.rank,
      r.staffName,
      r.department || '',
      r.evaluationCount,
      `${(r.positiveRate * 100).toFixed(2)}%`,
      r.averageStar,
      r.weightedScore,
    ]);
    exportRowsToExcel(`服务评分榜_${dayjs().format('YYYYMMDDHHmmss')}`, header, rowsData);
  };

  return (
    <div className="page-stack">
      {contextHolder}
      <Card variant="borderless">
        <Space size={16} wrap>
          <Statistic title="评价总数" value={summary.evaluationCount} />
          <Statistic title="好评率" value={`${(summary.positiveRate * 100).toFixed(1)}%`} />
          <Statistic title="平均分" value={summary.averageStar} />
        </Space>
      </Card>

      <Card variant="borderless">
        <Space wrap>
          <RangePicker value={range} onChange={(v) => setRange((v as [dayjs.Dayjs, dayjs.Dayjs]) || null)} />
          <Input
            allowClear
            placeholder="按部门筛选"
            style={{ width: 180 }}
            value={department}
            onChange={(e) => setDepartment(e.target.value)}
          />
          <Button
            type="primary"
            onClick={() => {
              setPage(1);
              void load();
            }}
          >
            查询
          </Button>
          <Button onClick={exportExcel}>导出 Excel</Button>
        </Space>
      </Card>

      <Card variant="borderless">
        <Tabs
          items={[
            {
              key: 'rating-board',
              label: '服务评分榜',
              children: (
                <Table
                  rowKey="staffId"
                  loading={loading}
                  columns={columns}
                  dataSource={rows}
                  pagination={{
                    current: page,
                    pageSize,
                    total,
                    showSizeChanger: true,
                    onChange: (p, s) => {
                      setPage(p);
                      setPageSize(s);
                    },
                  }}
                />
              ),
            },
            {
              key: 'eval-tags',
              label: '评价标签管理',
              children: <EvalTagManagementPage />,
            },
          ]}
        />
      </Card>
    </div>
  );
}
