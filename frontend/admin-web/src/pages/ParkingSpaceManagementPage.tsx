import { Button, Card, DatePicker, Form, Input, Modal, Select, Space, Statistic, Table, Tag, message } from 'antd';
import dayjs, { Dayjs } from 'dayjs';
import { useEffect, useMemo, useState } from 'react';
import { listOwners } from '../api/owners';
import {
  adminAssignParkingSpace,
  adminDeleteParkingSpace,
  adminListParkingSpaces,
  adminListVehicles,
  ownerListVehicles,
  adminParkingStats,
  adminSaveParkingSpace,
  adminUnbindParkingSpace,
} from '../api/vehicle';
import type { AdminOwnerItem, ParkingSpaceItem, VehicleItem } from '../api/types';
import { exportRowsToExcel } from '../utils/excel';

type SaveFormValues = {
  spaceCode: string;
  areaName?: string;
  areaBuilding?: string;
  areaFloor?: string;
  areaZone?: string;
  spaceType: 'FIXED' | 'TEMP';
  status: 'VACANT' | 'OCCUPIED' | 'RESERVED';
  remark?: string;
};

type AssignFormValues = {
  ownerId: number;
  vehicleId?: number;
  expireAt?: Dayjs;
};

function spaceTypeLabel(value?: string): string {
  if (value === 'FIXED') return '固定车位';
  if (value === 'TEMP') return '临停车位';
  return value || '-';
}

function spaceStatusLabel(value?: string): string {
  if (value === 'VACANT') return '空置';
  if (value === 'OCCUPIED') return '占用';
  if (value === 'RESERVED') return '预约';
  return value || '-';
}

function statusTag(status: ParkingSpaceItem['status']) {
  if (status === 'VACANT') return <Tag color="green">空置</Tag>;
  if (status === 'OCCUPIED') return <Tag color="processing">占用</Tag>;
  if (status === 'RESERVED') return <Tag color="gold">预约</Tag>;
  return <Tag>{status || '-'}</Tag>;
}

function formatDateTime(value?: string): string {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-';
}

export function ParkingSpaceManagementPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const [loading, setLoading] = useState(false);
  const [rows, setRows] = useState<ParkingSpaceItem[]>([]);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(20);
  const [total, setTotal] = useState(0);
  const [status, setStatus] = useState<string | undefined>();
  const [type, setType] = useState<string | undefined>();
  const [keyword, setKeyword] = useState('');
  const [stats, setStats] = useState({ totalSpaces: 0, vacantSpaces: 0, occupiedSpaces: 0, reservedSpaces: 0 });

  const [saveOpen, setSaveOpen] = useState(false);
  const [assignOpen, setAssignOpen] = useState(false);
  const [editing, setEditing] = useState<ParkingSpaceItem | null>(null);
  const [saveForm] = Form.useForm<SaveFormValues>();
  const [assignForm] = Form.useForm<AssignFormValues>();
  const [ownerOptions, setOwnerOptions] = useState<AdminOwnerItem[]>([]);
  const [vehicleOptions, setVehicleOptions] = useState<VehicleItem[]>([]);

  const load = async (nextPage = page, nextSize = size) => {
    setLoading(true);
    try {
      const [listRes, statRes] = await Promise.all([
        adminListParkingSpaces({ status, type, keyword: keyword.trim() || undefined, page: nextPage - 1, size: nextSize }),
        adminParkingStats(),
      ]);
      setRows(listRes.content || []);
      setTotal(listRes.totalElements || 0);
      setStats(statRes);
      setPage(nextPage);
      setSize(nextSize);
    } catch (error) {
      msgApi.error((error as Error).message || '加载车位列表失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load(1, size);
  }, []);

  const resetFilters = () => {
    setKeyword('');
    setStatus(undefined);
    setType(undefined);
    void load(1, size);
  };

  const searchOwners = async (keywordText?: string) => {
    const res = await listOwners({ page: 0, size: 20, keyword: keywordText || undefined });
    setOwnerOptions(res.content || []);
  };

  const searchVehicles = async (keywordText?: string) => {
    const text = (keywordText || '').trim();
    const maybeMobile = /^\d{6,}$/.test(text) ? text : undefined;
    const maybePlate = text && !maybeMobile ? text : undefined;
    const res = await adminListVehicles({
      page: 0,
      size: 20,
      status: 'APPROVED',
      plateNo: maybePlate,
      ownerName: maybePlate,
      ownerMobile: maybeMobile,
    });
    setVehicleOptions(res.content || []);
  };

  const loadOwnerVehicles = async (ownerId: number) => {
    const rows = await ownerListVehicles(ownerId);
    const approved = (rows || []).filter((item) => item.status === 'APPROVED');
    setVehicleOptions(approved);
  };

  const columns = useMemo(
    () => [
      { title: '车位编号', dataIndex: 'spaceCode', width: 130 },
      {
        title: '区域',
        width: 280,
        render: (_: unknown, row: ParkingSpaceItem) =>
          [row.areaName, row.areaBuilding, row.areaFloor, row.areaZone].filter(Boolean).join(' / ') || '-',
      },
      { title: '类型', dataIndex: 'spaceType', width: 110, render: (v?: string) => spaceTypeLabel(v) },
      { title: '状态', dataIndex: 'status', width: 100, render: statusTag },
      { title: '业主ID', dataIndex: 'ownerId', width: 100, render: (v?: number) => v || '-' },
      { title: '车辆ID', dataIndex: 'currentVehicleId', width: 100, render: (v?: number) => v || '-' },
      { title: '到期时间', dataIndex: 'expireAt', width: 180, render: (v?: string) => formatDateTime(v) },
      { title: '备注', dataIndex: 'remark', render: (v?: string) => v || '-' },
      {
        title: '操作',
        width: 280,
        render: (_: unknown, row: ParkingSpaceItem) => (
          <Space size={4}>
            <Button
              size="small"
              onClick={() => {
                setEditing(row);
                saveForm.setFieldsValue({
                  spaceCode: row.spaceCode,
                  areaName: row.areaName,
                  areaBuilding: row.areaBuilding,
                  areaFloor: row.areaFloor,
                  areaZone: row.areaZone,
                  spaceType: (row.spaceType as SaveFormValues['spaceType']) || 'FIXED',
                  status: (row.status as SaveFormValues['status']) || 'VACANT',
                  remark: row.remark,
                });
                setSaveOpen(true);
              }}
            >
              编辑
            </Button>
            <Button
              size="small"
              onClick={() => {
                setEditing(row);
                assignForm.resetFields();
                void searchOwners();
                void searchVehicles();
                setAssignOpen(true);
              }}
            >
              分配
            </Button>
            <Button
              size="small"
              onClick={async () => {
                try {
                  await adminUnbindParkingSpace(row.id);
                  msgApi.success('已解绑');
                  await load(page, size);
                } catch (error) {
                  msgApi.error((error as Error).message || '解绑失败');
                }
              }}
            >
              解绑
            </Button>
            <Button
              size="small"
              danger
              onClick={async () => {
                try {
                  await adminDeleteParkingSpace(row.id);
                  msgApi.success('已删除');
                  await load(page, size);
                } catch (error) {
                  msgApi.error((error as Error).message || '删除失败');
                }
              }}
            >
              删除
            </Button>
          </Space>
        ),
      },
    ],
    [assignForm, msgApi, page, saveForm, size],
  );

  return (
    <div className="page-stack admin-list-console parking-console parking-space-console">
      {contextHolder}

      <Card variant="borderless" className="parking-stats-card parking-space-stats-card">
        <Space size={16} wrap>
          <Statistic title="车位总数" value={stats.totalSpaces} />
          <Statistic title="空置车位" value={stats.vacantSpaces} />
          <Statistic title="占用车位" value={stats.occupiedSpaces} />
          <Statistic title="预约车位" value={stats.reservedSpaces} />
        </Space>
      </Card>

      <Card variant="borderless" className="staff-filter-card">
        <Space wrap>
          <Input
            placeholder="搜索车位编号/区域/楼栋/楼层/分区"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            onPressEnter={() => void load(1, size)}
            style={{ width: 280 }}
          />
          <Select
            allowClear
            value={type}
            onChange={setType}
            style={{ width: 130 }}
            placeholder="车位类型"
            options={[{ label: '固定车位', value: 'FIXED' }, { label: '临停车位', value: 'TEMP' }]}
          />
          <Select
            allowClear
            value={status}
            onChange={setStatus}
            style={{ width: 130 }}
            placeholder="状态"
            options={[
              { label: '空置', value: 'VACANT' },
              { label: '占用', value: 'OCCUPIED' },
              { label: '预约', value: 'RESERVED' },
            ]}
          />
          <Button type="primary" onClick={() => void load(1, size)}>查询</Button>
          <Button onClick={resetFilters}>重置</Button>
          <Button
            onClick={() => {
              setEditing(null);
              saveForm.resetFields();
              saveForm.setFieldsValue({ spaceType: 'FIXED', status: 'VACANT' });
              setSaveOpen(true);
            }}
          >
            新增车位
          </Button>
          <Button
            onClick={() => {
              exportRowsToExcel(
                `车位数据_${dayjs().format('YYYY-MM-DD')}`,
                ['车位编号', '区域', '楼栋', '楼层', '分区', '类型', '状态', '业主ID', '车辆ID', '到期时间'],
                rows.map((r) => [
                  r.spaceCode,
                  r.areaName || '-',
                  r.areaBuilding || '-',
                  r.areaFloor || '-',
                  r.areaZone || '-',
                  spaceTypeLabel(r.spaceType),
                  spaceStatusLabel(r.status),
                  r.ownerId || '-',
                  r.currentVehicleId || '-',
                  formatDateTime(r.expireAt),
                ]),
              );
            }}
          >
            导出 Excel
          </Button>
        </Space>
      </Card>

      <Card variant="borderless" className="staff-table-card parking-space-table-card">
        <Table
          rowKey="id"
          loading={loading}
          columns={columns}
          dataSource={rows}
          scroll={{ x: 1500 }}
          pagination={{
            current: page,
            pageSize: size,
            total,
            showSizeChanger: true,
            onChange: (p, s) => void load(p, s),
          }}
        />
      </Card>

      <Modal
        title={editing ? '编辑车位' : '新增车位'}
        open={saveOpen}
        onCancel={() => setSaveOpen(false)}
        onOk={() => saveForm.submit()}
        destroyOnClose
      >
        <Form
          form={saveForm}
          layout="vertical"
          onFinish={async (values) => {
            try {
              await adminSaveParkingSpace({
                id: editing?.id,
                spaceCode: values.spaceCode,
                areaName: values.areaName,
                areaBuilding: values.areaBuilding,
                areaFloor: values.areaFloor,
                areaZone: values.areaZone,
                spaceType: values.spaceType,
                status: values.status,
                remark: values.remark,
              });
              msgApi.success('保存成功');
              setSaveOpen(false);
              await load(page, size);
            } catch (error) {
              msgApi.error((error as Error).message || '保存失败');
            }
          }}
        >
          <Form.Item name="spaceCode" label="车位编号" rules={[{ required: true, message: '请输入车位编号' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="areaName" label="区域名称"><Input placeholder="例如：东区地库" /></Form.Item>
          <Form.Item name="areaBuilding" label="楼栋"><Input placeholder="例如：3号楼" /></Form.Item>
          <Form.Item name="areaFloor" label="楼层"><Input placeholder="例如：B2" /></Form.Item>
          <Form.Item name="areaZone" label="分区"><Input placeholder="例如：A区" /></Form.Item>
          <Form.Item name="spaceType" label="类型" initialValue="FIXED">
            <Select options={[{ label: '固定车位', value: 'FIXED' }, { label: '临停车位', value: 'TEMP' }]} />
          </Form.Item>
          <Form.Item name="status" label="状态" initialValue="VACANT">
            <Select options={[{ label: '空置', value: 'VACANT' }, { label: '占用', value: 'OCCUPIED' }, { label: '预约', value: 'RESERVED' }]} />
          </Form.Item>
          <Form.Item name="remark" label="备注"><Input.TextArea rows={3} /></Form.Item>
        </Form>
      </Modal>

      <Modal
        title={`分配车位${editing ? `：${editing.spaceCode}` : ''}`}
        open={assignOpen}
        onCancel={() => setAssignOpen(false)}
        onOk={() => assignForm.submit()}
        destroyOnClose
      >
        <Form
          form={assignForm}
          layout="vertical"
          onFinish={async (values) => {
            if (!editing) return;
            try {
              await adminAssignParkingSpace(editing.id, {
                ownerId: Number(values.ownerId),
                vehicleId: values.vehicleId ? Number(values.vehicleId) : undefined,
                expireAt: values.expireAt ? values.expireAt.toISOString() : undefined,
              });
              msgApi.success('分配成功');
              setAssignOpen(false);
              await load(page, size);
            } catch (error) {
              msgApi.error((error as Error).message || '分配失败');
            }
          }}
        >
          <Form.Item name="ownerId" label="选择业主" rules={[{ required: true, message: '请选择业主' }]}>
            <Select
              showSearch
              placeholder="输入姓名或手机号搜索"
              filterOption={false}
              onSearch={(v) => {
                void searchOwners(v);
              }}
              onChange={(value) => {
                assignForm.setFieldValue('vehicleId', undefined);
                void loadOwnerVehicles(Number(value));
              }}
              options={ownerOptions.map((o) => ({
                label: `${o.name}（${o.mobile || '-'}）`,
                value: o.id,
              }))}
            />
          </Form.Item>
          <Form.Item name="vehicleId" label="选择车辆（可选）">
            <Select
              showSearch
              allowClear
              placeholder="可不选；选择后将绑定到指定车辆"
              filterOption={false}
              onSearch={(v) => {
                void searchVehicles(v);
              }}
              options={vehicleOptions.map((v) => ({
                label: `${v.plateNo}（业主ID:${v.ownerId}）`,
                value: v.id,
              }))}
            />
          </Form.Item>
          <Form.Item name="expireAt" label="到期时间(可选)">
            <DatePicker showTime style={{ width: '100%' }} />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
