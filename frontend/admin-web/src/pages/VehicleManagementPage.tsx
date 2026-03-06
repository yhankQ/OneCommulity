import { Button, Card, Form, Input, Modal, Select, Space, Statistic, Table, Tag, message } from 'antd';
import dayjs from 'dayjs';
import { useEffect, useMemo, useState } from 'react';
import {
  adminAuditVehicle,
  adminCreateVehicle,
  adminDeleteVehicle,
  adminExportVehicles,
  adminGetVehicleById,
  adminImportVehicles,
  adminListVehicles,
  adminUpdateVehicle,
  adminVehicleStats,
} from '../api/vehicle';
import { DetailActionBar } from '../components/DetailActionBar';
import type { VehicleItem } from '../api/types';
import { exportRowsToExcel } from '../utils/excel';
import { friendlyTime } from '../utils/time';

const COLOR_OPTIONS = ['白色', '黑色', '银色', '灰色', '红色', '蓝色', '绿色', '黄色', '棕色'];
const BRAND_MODEL_OPTIONS = [
  { value: '比亚迪-秦PLUS' },
  { value: '比亚迪-宋PLUS' },
  { value: '特斯拉-Model 3' },
  { value: '特斯拉-Model Y' },
  { value: '大众-朗逸' },
  { value: '丰田-卡罗拉' },
  { value: '本田-雅阁' },
  { value: '宝马-3系' },
  { value: '奥迪-A4L' },
  { value: '奔驰-C级' },
];

function statusTag(status: VehicleItem['status']) {
  if (status === 'APPROVED') return <Tag color="green">已通过</Tag>;
  if (status === 'REJECTED') return <Tag color="red">已驳回</Tag>;
  if (status === 'PENDING_MATERIAL') return <Tag color="orange">待补充材料</Tag>;
  return <Tag color="gold">待审核</Tag>;
}

function statusLabel(status?: string): string {
  if (status === 'APPROVED') return '已通过';
  if (status === 'REJECTED') return '已驳回';
  if (status === 'PENDING_MATERIAL') return '待补充材料';
  return '待审核';
}

function downloadVehicleImportTemplate() {
  exportRowsToExcel(
    '停车车辆导入模板',
    ['车牌号(必填)', '业主ID(新增时必填)', '房号', '品牌', '型号', '颜色'],
    [['京A12345', 10001, '1栋1单元101', '比亚迪', '秦PLUS', '白色']],
  );
}

export function VehicleManagementPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const [loading, setLoading] = useState(false);
  const [importing, setImporting] = useState(false);
  const [rows, setRows] = useState<VehicleItem[]>([]);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(20);
  const [total, setTotal] = useState(0);

  const [plateNo, setPlateNo] = useState('');
  const [houseNo, setHouseNo] = useState('');
  const [ownerName, setOwnerName] = useState('');
  const [ownerMobile, setOwnerMobile] = useState('');
  const [status, setStatus] = useState<string | undefined>();

  const [stats, setStats] = useState({ totalVehicles: 0, pendingVehicles: 0, approvedVehicles: 0, openAlerts: 0 });

  const [createOpen, setCreateOpen] = useState(false);
  const [editOpen, setEditOpen] = useState(false);
  const [editing, setEditing] = useState<VehicleItem | null>(null);
  const [createForm] = Form.useForm();
  const [editForm] = Form.useForm();

  const load = async (nextPage = page, nextSize = size) => {
    setLoading(true);
    try {
      const [listRes, statsRes] = await Promise.all([
        adminListVehicles({
          plateNo: plateNo.trim() || undefined,
          houseNo: houseNo.trim() || undefined,
          ownerName: ownerName.trim() || undefined,
          ownerMobile: ownerMobile.trim() || undefined,
          status,
          page: nextPage - 1,
          size: nextSize,
        }),
        adminVehicleStats(),
      ]);
      setRows(listRes.content || []);
      setTotal(listRes.totalElements || 0);
      setStats(statsRes);
      setPage(nextPage);
      setSize(nextSize);
    } catch (error) {
      msgApi.error((error as Error).message || '加载车辆列表失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load(1, size);
  }, []);

  useEffect(() => {
    const handler = (event: Event) => {
      const custom = event as CustomEvent<{ pageKey?: string; targetId?: number }>;
      if (custom.detail?.pageKey !== 'vehicle' || !custom.detail?.targetId) return;
      void (async () => {
        try {
          const data = await adminGetVehicleById(custom.detail.targetId as number);
          const vehicle = data?.vehicle;
          if (!vehicle?.id) {
            msgApi.warning('目标车辆不存在');
            return;
          }
          setEditing(vehicle);
          editForm.setFieldsValue({
            brandModel: vehicle.brand && vehicle.model ? `${vehicle.brand}-${vehicle.model}` : undefined,
            color: vehicle.color,
            houseNo: vehicle.houseNo,
            photoUrl: vehicle.photoUrl,
          });
          setEditOpen(true);
        } catch {
          msgApi.warning('目标车辆不存在或无法打开');
        }
      })();
    };
    window.addEventListener('oc-admin-open-target', handler as EventListener);
    return () => window.removeEventListener('oc-admin-open-target', handler as EventListener);
  }, [editForm, msgApi]);

  const resetFilters = () => {
    setPlateNo('');
    setHouseNo('');
    setOwnerName('');
    setOwnerMobile('');
    setStatus(undefined);
    void load(1, size);
  };

  const columns = useMemo(
    () => [
      {
        title: '车牌号',
        dataIndex: 'plateNo',
        width: 180,
        render: (_: unknown, row: VehicleItem) => (
          <Space size={6}>
            <span>{row.plateNo || '-'}</span>
            {row.plateType === 'NEW_ENERGY' ? <Tag color="green">新能源</Tag> : null}
          </Space>
        ),
      },
      { title: '房号', dataIndex: 'houseNo', width: 120, render: (v?: string) => v || '-' },
      { title: '品牌', dataIndex: 'brand', width: 120, render: (v?: string) => v || '-' },
      { title: '车型', dataIndex: 'model', width: 120, render: (v?: string) => v || '-' },
      { title: '颜色', dataIndex: 'color', width: 100, render: (v?: string) => v || '-' },
      { title: '状态', dataIndex: 'status', width: 130, render: (v: VehicleItem['status']) => statusTag(v) },
      { title: '审核备注', dataIndex: 'auditRemark', render: (v?: string) => v || '-' },
      { title: '更新时间', dataIndex: 'updatedAt', width: 170, render: (v?: string) => friendlyTime(v) },
      {
        title: '操作',
        width: 340,
        render: (_: unknown, row: VehicleItem) => (
          <Space size={4}>
            <Button
              size="small"
              onClick={async () => {
                try {
                  await adminAuditVehicle(row.id, { status: 'APPROVED', remark: '审核通过' });
                  msgApi.success('已审核通过');
                  await load(page, size);
                } catch (e) {
                  msgApi.error((e as Error).message || '操作失败');
                }
              }}
            >
              通过
            </Button>
            <Button
              size="small"
              onClick={async () => {
                try {
                  await adminAuditVehicle(row.id, { status: 'PENDING_MATERIAL', remark: '请补充车辆照片或材料' });
                  msgApi.success('已设为待补充材料');
                  await load(page, size);
                } catch (e) {
                  msgApi.error((e as Error).message || '操作失败');
                }
              }}
            >
              待补充
            </Button>
            <Button
              size="small"
              danger
              onClick={async () => {
                try {
                  await adminAuditVehicle(row.id, { status: 'REJECTED', remark: '资料不完整或不符合规范' });
                  msgApi.success('已驳回');
                  await load(page, size);
                } catch (e) {
                  msgApi.error((e as Error).message || '操作失败');
                }
              }}
            >
              驳回
            </Button>
            <Button
              size="small"
              onClick={() => {
                setEditing(row);
                editForm.setFieldsValue({
                  brandModel: row.brand && row.model ? `${row.brand}-${row.model}` : undefined,
                  color: row.color,
                  houseNo: row.houseNo,
                  photoUrl: row.photoUrl,
                });
                setEditOpen(true);
              }}
            >
              编辑
            </Button>
            <Button
              size="small"
              danger
              onClick={() => {
                Modal.confirm({
                  title: '确认删除该车辆吗？',
                  content: row.plateNo,
                  onOk: async () => {
                    try {
                      await adminDeleteVehicle(row.id);
                      msgApi.success('已删除');
                      await load(page, size);
                    } catch (e) {
                      msgApi.error((e as Error).message || '删除失败');
                    }
                  },
                });
              }}
            >
              删除
            </Button>
          </Space>
        ),
      },
    ],
    [editForm, msgApi, page, size],
  );

  return (
    <div className="page-stack admin-list-console vehicle-console">
      {contextHolder}

      <Card variant="borderless" className="vehicle-stats-card">
        <Space size={16} wrap>
          <Statistic title="车辆总数" value={stats.totalVehicles} />
          <Statistic title="待审核" value={stats.pendingVehicles} />
          <Statistic title="已通过" value={stats.approvedVehicles} />
          <Statistic title="未处理告警" value={stats.openAlerts} />
        </Space>
      </Card>

      <Card variant="borderless" className="staff-filter-card">
        <Space wrap>
          <Input placeholder="车牌号" value={plateNo} onChange={(e) => setPlateNo(e.target.value)} onPressEnter={() => void load(1, size)} style={{ width: 140 }} />
          <Input placeholder="房号" value={houseNo} onChange={(e) => setHouseNo(e.target.value)} onPressEnter={() => void load(1, size)} style={{ width: 140 }} />
          <Input placeholder="业主姓名" value={ownerName} onChange={(e) => setOwnerName(e.target.value)} onPressEnter={() => void load(1, size)} style={{ width: 140 }} />
          <Input placeholder="业主手机号" value={ownerMobile} onChange={(e) => setOwnerMobile(e.target.value)} onPressEnter={() => void load(1, size)} style={{ width: 150 }} />
          <Select
            allowClear
            value={status}
            onChange={setStatus}
            style={{ width: 150 }}
            options={[
              { label: '待审核', value: 'PENDING' },
              { label: '待补充材料', value: 'PENDING_MATERIAL' },
              { label: '已通过', value: 'APPROVED' },
              { label: '已驳回', value: 'REJECTED' },
            ]}
            placeholder="审核状态"
          />
          <Button type="primary" onClick={() => void load(1, size)}>查询</Button>
          <Button onClick={resetFilters}>重置</Button>
          <Button onClick={() => {
            createForm.resetFields();
            setCreateOpen(true);
          }}>
            录入车辆
          </Button>
          <Button
            loading={importing}
            onClick={() => {
              const input = document.createElement('input');
              input.type = 'file';
              input.accept = '.csv,.xls,.xlsx';
              input.onchange = async () => {
                const file = input.files?.[0];
                if (!file) return;
                setImporting(true);
                try {
                  const result = await adminImportVehicles(file, true);
                  msgApi.success(`导入完成：新增${result.imported}条，更新${result.updated}条`);
                  if (result.errorCount > 0) {
                    msgApi.warning(`有${result.errorCount}条失败，请检查导入模板`);
                  }
                  await load(1, size);
                } catch (error) {
                  msgApi.error((error as Error).message || '导入失败');
                } finally {
                  setImporting(false);
                }
              };
              input.click();
            }}
          >
            导入车辆数据
          </Button>
          <Button onClick={downloadVehicleImportTemplate}>下载导入模板</Button>
          <Button
            onClick={async () => {
              try {
                const data = await adminExportVehicles(status);
                exportRowsToExcel(
                  `车辆数据_${dayjs().format('YYYY-MM-DD')}`,
                  ['车牌号', '车牌类型', '房号', '品牌', '车型', '颜色', '状态', '审核备注'],
                  data.map((v) => [
                    v.plateNo,
                    v.plateType === 'NEW_ENERGY' ? '新能源' : '普通',
                    v.houseNo || '-',
                    v.brand || '-',
                    v.model || '-',
                    v.color || '-',
                    statusLabel(v.status),
                    v.auditRemark || '-',
                  ]),
                );
              } catch (error) {
                msgApi.error((error as Error).message || '导出失败');
              }
            }}
          >
            导出 Excel
          </Button>
        </Space>
      </Card>

      <Card variant="borderless" className="staff-table-card vehicle-table-card">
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
        title="录入车辆"
        open={createOpen}
        onCancel={() => setCreateOpen(false)}
        onOk={() => createForm.submit()}
        destroyOnClose
      >
        <Form
          form={createForm}
          layout="vertical"
          onFinish={async (values) => {
            const [brand = '', model = ''] = String(values.brandModel || '').split('-');
            try {
              await adminCreateVehicle({
                ownerId: Number(values.ownerId),
                plateNo: String(values.plateNo || '').trim().toUpperCase(),
                brand: brand || undefined,
                model: model || undefined,
                color: values.color,
                houseNo: values.houseNo,
                photoUrl: values.photoUrl,
              });
              msgApi.success('录入成功');
              setCreateOpen(false);
              await load(1, size);
            } catch (error) {
              msgApi.error((error as Error).message || '录入失败');
            }
          }}
        >
          <Form.Item name="ownerId" label="业主ID" rules={[{ required: true, message: '请输入业主ID' }]}>
            <Input placeholder="例如：10001" />
          </Form.Item>
          <Form.Item name="plateNo" label="车牌号" rules={[{ required: true, message: '请输入车牌号' }]}>
            <Input placeholder="例如：沪A12345" />
          </Form.Item>
          <Form.Item name="brandModel" label="品牌/车型">
            <Select
              showSearch
              allowClear
              placeholder="可选择或搜索品牌车型"
              options={BRAND_MODEL_OPTIONS}
              filterOption={(input, option) => String(option?.value || '').toLowerCase().includes(input.toLowerCase())}
            />
          </Form.Item>
          <Form.Item name="color" label="颜色">
            <Select allowClear placeholder="请选择颜色" options={COLOR_OPTIONS.map((x) => ({ label: x, value: x }))} />
          </Form.Item>
          <Form.Item name="houseNo" label="房号"><Input /></Form.Item>
          <Form.Item name="photoUrl" label="车辆照片URL"><Input placeholder="可选" /></Form.Item>
        </Form>
      </Modal>

      <Modal
        title="编辑车辆"
        open={editOpen}
        onCancel={() => setEditOpen(false)}
        onOk={() => editForm.submit()}
        destroyOnClose
      >
        <DetailActionBar
          targetId={editing?.id}
          onEdit={() => {}}
          onFlow={() => {}}
          onExport={() => msgApi.info('车辆导出请使用列表导出')}
          onViewLogs={() => msgApi.info('车辆审核状态可在列表状态列查看')}
        />
        <Form
          form={editForm}
          layout="vertical"
          onFinish={async (values) => {
            if (!editing) return;
            const [brand = '', model = ''] = String(values.brandModel || '').split('-');
            try {
              await adminUpdateVehicle(editing.id, {
                brand: brand || undefined,
                model: model || undefined,
                color: values.color,
                houseNo: values.houseNo,
                photoUrl: values.photoUrl,
              });
              msgApi.success('保存成功');
              setEditOpen(false);
              await load(page, size);
            } catch (error) {
              msgApi.error((error as Error).message || '保存失败');
            }
          }}
        >
          <Form.Item name="brandModel" label="品牌/车型">
            <Select
              showSearch
              allowClear
              placeholder="请选择或搜索品牌车型"
              options={BRAND_MODEL_OPTIONS}
              filterOption={(input, option) => String(option?.value || '').toLowerCase().includes(input.toLowerCase())}
            />
          </Form.Item>
          <Form.Item name="color" label="颜色">
            <Select allowClear placeholder="请选择颜色" options={COLOR_OPTIONS.map((x) => ({ label: x, value: x }))} />
          </Form.Item>
          <Form.Item name="houseNo" label="房号"><Input /></Form.Item>
          <Form.Item name="photoUrl" label="车辆照片URL"><Input placeholder="可选" /></Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
