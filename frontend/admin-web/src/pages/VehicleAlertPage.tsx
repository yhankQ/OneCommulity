import { Button, Card, Input, Select, Space, Table, Tag, message } from 'antd';
import dayjs from 'dayjs';
import { useEffect, useMemo, useState } from 'react';
import { adminDetectVehicleAlerts, adminHandleVehicleAlert, adminListVehicleAlerts } from '../api/vehicle';
import type { VehicleAlertItem } from '../api/types';
import { friendlyTime } from '../utils/time';
import { readSession } from '../session';

function alertTypeLabel(type: string): string {
  if (type === 'UNREGISTERED') return '未登记车辆';
  if (type === 'BLACKLIST') return '黑名单车辆';
  if (type === 'OVERTIME') return '超时停车';
  return type || '-';
}

function alertLevelTag(level: string) {
  if (level === 'HIGH') return <Tag color="error">高</Tag>;
  if (level === 'MEDIUM') return <Tag color="gold">中</Tag>;
  return <Tag color="default">低</Tag>;
}

function statusTag(status: string) {
  return status === 'OPEN' ? <Tag color="error">未处理</Tag> : <Tag color="success">已处理</Tag>;
}

export function VehicleAlertPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const session = readSession();
  const [loading, setLoading] = useState(false);
  const [rows, setRows] = useState<VehicleAlertItem[]>([]);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(20);
  const [total, setTotal] = useState(0);
  const [type, setType] = useState<string | undefined>();
  const [status, setStatus] = useState<string | undefined>();
  const [keyword, setKeyword] = useState('');

  const load = async () => {
    setLoading(true);
    try {
      const res = await adminListVehicleAlerts({ type, status, page: page - 1, size });
      const source = res.content || [];
      const data = source.filter((item) => !keyword.trim() || item.plateNo?.includes(keyword.trim()));
      setRows(data);
      setTotal(res.totalElements || 0);
    } catch (error) {
      msgApi.error((error as Error).message || '加载车辆告警失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, [page, size]);

  const columns = useMemo(
    () => [
      {
        title: '告警类型',
        dataIndex: 'alertType',
        width: 140,
        render: (v: string) => alertTypeLabel(v),
      },
      { title: '车牌号', dataIndex: 'plateNo', width: 130, render: (v?: string) => v || '-' },
      {
        title: '等级',
        dataIndex: 'alertLevel',
        width: 90,
        render: (v: string) => alertLevelTag(v),
      },
      {
        title: '状态',
        dataIndex: 'status',
        width: 100,
        render: (v: string) => statusTag(v),
      },
      { title: '详情', dataIndex: 'detailText', render: (v?: string) => v || '-' },
      {
        title: '创建时间',
        dataIndex: 'createdAt',
        width: 170,
        render: (v?: string) => friendlyTime(v),
      },
      {
        title: '处理时间',
        dataIndex: 'handledAt',
        width: 180,
        render: (v?: string) => (v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-'),
      },
      {
        title: '操作',
        width: 140,
        render: (_: unknown, row: VehicleAlertItem) => (
          <Button
            size="small"
            disabled={row.status !== 'OPEN'}
            onClick={async () => {
              try {
                await adminHandleVehicleAlert(row.id, {
                  handlerId: session?.userId || 1,
                  status: 'RESOLVED',
                  detailText: '已联系车主并完成处理',
                });
                msgApi.success('已处理');
                await load();
              } catch (error) {
                msgApi.error((error as Error).message || '处理失败');
              }
            }}
          >
            标记处理
          </Button>
        ),
      },
    ],
    [msgApi, session?.userId],
  );

  return (
    <div className="page-stack admin-list-console parking-console vehicle-alert-console">
      {contextHolder}
      <Card variant="borderless" className="staff-filter-card">
        <Space wrap>
          <Input
            placeholder="车牌号关键词"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            style={{ width: 170 }}
          />
          <Select
            allowClear
            placeholder="告警类型"
            value={type}
            onChange={setType}
            style={{ width: 160 }}
            options={[
              { label: '未登记车辆', value: 'UNREGISTERED' },
              { label: '黑名单车辆', value: 'BLACKLIST' },
              { label: '超时停车', value: 'OVERTIME' },
            ]}
          />
          <Select
            allowClear
            placeholder="处理状态"
            value={status}
            onChange={setStatus}
            style={{ width: 140 }}
            options={[
              { label: '未处理', value: 'OPEN' },
              { label: '已处理', value: 'RESOLVED' },
            ]}
          />
          <Button type="primary" onClick={() => { setPage(1); void load(); }}>
            查询
          </Button>
          <Button
            onClick={async () => {
              try {
                const res = await adminDetectVehicleAlerts();
                msgApi.success(`检测完成，新增 ${res.detectedCount} 条告警`);
                await load();
              } catch (error) {
                msgApi.error((error as Error).message || '检测失败');
              }
            }}
          >
            执行告警检测
          </Button>
        </Space>
      </Card>
      <Card variant="borderless" className="staff-table-card vehicle-alert-table-card">
        <Table
          rowKey="id"
          loading={loading}
          columns={columns}
          dataSource={rows}
          pagination={{
            current: page,
            pageSize: size,
            total,
            showSizeChanger: true,
            onChange: (p, s) => {
              setPage(p);
              setSize(s);
            },
          }}
        />
      </Card>
    </div>
  );
}
