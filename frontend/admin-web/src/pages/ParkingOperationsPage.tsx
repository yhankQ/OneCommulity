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
  Tag,
  message,
} from 'antd';
import dayjs, { Dayjs } from 'dayjs';
import { useEffect, useMemo, useState } from 'react';
import {
  adminListParkingDiscountCampaigns,
  adminListParkingReservations,
  adminListParkingFeeRules,
  adminParkingFinanceSummary,
  adminReviewParkingReservation,
  adminSaveParkingDiscountCampaign,
  adminSaveParkingFeeRule,
} from '../api/vehicle';
import type { ParkingDiscountCampaignItem, ParkingFeeRuleItem, ParkingFinanceSummary, ParkingReservationItem } from '../api/types';
import { exportRowsToExcel } from '../utils/excel';

type RuleFormValues = {
  ruleName: string;
  ruleType: 'TEMP' | 'MONTHLY' | 'VIP';
  priceAmount: number;
  unitText?: string;
  enabled: boolean;
  remark?: string;
};

type CampaignFormValues = {
  campaignName: string;
  discountType: 'AMOUNT' | 'PERCENT';
  discountValue: number;
  minAmount?: number;
  startAt: Dayjs;
  endAt: Dayjs;
  enabled: boolean;
  remark?: string;
};

function formatDateTime(value?: string): string {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-';
}

function ruleTypeLabel(value?: string): string {
  if (value === 'MONTHLY') return '月卡';
  if (value === 'VIP') return 'VIP';
  if (value === 'TEMP') return '临停';
  return value || '-';
}

function discountTypeLabel(value?: string): string {
  if (value === 'PERCENT') return '折扣(%)';
  if (value === 'AMOUNT') return '立减(元)';
  return value || '-';
}

function reservationStatusTag(status?: string) {
  switch ((status || '').toUpperCase()) {
    case 'PENDING':
      return <Tag color="gold">待处理</Tag>;
    case 'APPROVED':
      return <Tag color="success">已通过</Tag>;
    case 'REJECTED':
      return <Tag color="error">已驳回</Tag>;
    case 'CANCELLED':
      return <Tag>已取消</Tag>;
    default:
      return <Tag>{status || '-'}</Tag>;
  }
}

export function ParkingOperationsPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const [loading, setLoading] = useState(false);
  const [ruleModalOpen, setRuleModalOpen] = useState(false);
  const [campaignModalOpen, setCampaignModalOpen] = useState(false);
  const [editingRule, setEditingRule] = useState<ParkingFeeRuleItem | null>(null);
  const [editingCampaign, setEditingCampaign] = useState<ParkingDiscountCampaignItem | null>(null);
  const [feeRules, setFeeRules] = useState<ParkingFeeRuleItem[]>([]);
  const [campaigns, setCampaigns] = useState<ParkingDiscountCampaignItem[]>([]);
  const [finance, setFinance] = useState<ParkingFinanceSummary | null>(null);
  const [from, setFrom] = useState<Dayjs | null>(dayjs().subtract(30, 'day'));
  const [to, setTo] = useState<Dayjs | null>(dayjs());
  const [reservationLoading, setReservationLoading] = useState(false);
  const [reservationRows, setReservationRows] = useState<ParkingReservationItem[]>([]);
  const [reservationPage, setReservationPage] = useState(1);
  const [reservationPageSize, setReservationPageSize] = useState(10);
  const [reservationTotal, setReservationTotal] = useState(0);
  const [reservationStatus, setReservationStatus] = useState<string>('ALL');
  const [reservationPlate, setReservationPlate] = useState('');
  const [ruleForm] = Form.useForm<RuleFormValues>();
  const [campaignForm] = Form.useForm<CampaignFormValues>();

  const loadReservations = async (
    nextPage = reservationPage,
    nextSize = reservationPageSize,
    nextPlate = reservationPlate,
    nextStatus = reservationStatus,
  ) => {
    setReservationLoading(true);
    try {
      const res = await adminListParkingReservations({
        plateNo: nextPlate.trim() || undefined,
        status: nextStatus === 'ALL' ? undefined : nextStatus,
        page: nextPage - 1,
        size: nextSize,
      });
      setReservationRows(res.content || []);
      setReservationTotal(res.totalElements || 0);
      setReservationPage(nextPage);
      setReservationPageSize(nextSize);
    } catch (error) {
      msgApi.error((error as Error).message || '加载访客车辆登记失败');
    } finally {
      setReservationLoading(false);
    }
  };

  const load = async () => {
    setLoading(true);
    try {
      const [ruleData, campaignData, financeData] = await Promise.all([
        adminListParkingFeeRules(),
        adminListParkingDiscountCampaigns(),
        adminParkingFinanceSummary({
          from: from ? from.toISOString() : undefined,
          to: to ? to.toISOString() : undefined,
        }),
      ]);
      setFeeRules(ruleData || []);
      setCampaigns(campaignData || []);
      setFinance(financeData);
      await loadReservations(1, reservationPageSize);
    } catch (error) {
      msgApi.error((error as Error).message || '加载停车运营数据失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  const feeRuleColumns = useMemo(
    () => [
      { title: '规则名称', dataIndex: 'ruleName', width: 180, render: (v?: string) => v || '-' },
      {
        title: '规则类型',
        dataIndex: 'ruleType',
        width: 120,
        render: (value: string) => ruleTypeLabel(value),
      },
      { title: '金额(元)', dataIndex: 'priceAmount', width: 120, render: (v?: number) => v ?? '-' },
      { title: '单位', dataIndex: 'unitText', width: 120, render: (v?: string) => v || '-' },
      {
        title: '状态',
        dataIndex: 'enabled',
        width: 100,
        render: (enabled: boolean) => (enabled ? <Tag color="success">启用</Tag> : <Tag>停用</Tag>),
      },
      { title: '备注', dataIndex: 'remark', render: (v?: string) => v || '-' },
      {
        title: '操作',
        width: 100,
        render: (_: unknown, row: ParkingFeeRuleItem) => (
          <Button
            size="small"
            onClick={() => {
              setEditingRule(row);
              ruleForm.setFieldsValue({
                ruleName: row.ruleName,
                ruleType: (row.ruleType as RuleFormValues['ruleType']) || 'TEMP',
                priceAmount: row.priceAmount,
                unitText: row.unitText,
                enabled: row.enabled,
                remark: row.remark,
              });
              setRuleModalOpen(true);
            }}
          >
            编辑
          </Button>
        ),
      },
    ],
    [ruleForm],
  );

  const campaignColumns = useMemo(
    () => [
      { title: '活动名称', dataIndex: 'campaignName', width: 170, render: (v?: string) => v || '-' },
      {
        title: '优惠类型',
        dataIndex: 'discountType',
        width: 120,
        render: (v: string) => discountTypeLabel(v),
      },
      { title: '优惠值', dataIndex: 'discountValue', width: 100, render: (v?: number) => v ?? '-' },
      { title: '门槛金额', dataIndex: 'minAmount', width: 110, render: (v?: number) => v ?? '-' },
      { title: '开始时间', dataIndex: 'startAt', width: 170, render: (v?: string) => formatDateTime(v) },
      { title: '结束时间', dataIndex: 'endAt', width: 170, render: (v?: string) => formatDateTime(v) },
      {
        title: '状态',
        dataIndex: 'enabled',
        width: 100,
        render: (enabled: boolean) => (enabled ? <Tag color="success">启用</Tag> : <Tag>停用</Tag>),
      },
      {
        title: '操作',
        width: 90,
        render: (_: unknown, row: ParkingDiscountCampaignItem) => (
          <Button
            size="small"
            onClick={() => {
              setEditingCampaign(row);
              campaignForm.setFieldsValue({
                campaignName: row.campaignName,
                discountType: (row.discountType as CampaignFormValues['discountType']) || 'AMOUNT',
                discountValue: row.discountValue,
                minAmount: row.minAmount,
                startAt: dayjs(row.startAt),
                endAt: dayjs(row.endAt),
                enabled: row.enabled,
                remark: row.remark,
              });
              setCampaignModalOpen(true);
            }}
          >
            编辑
          </Button>
        ),
      },
    ],
    [campaignForm],
  );

  const reservationColumns = useMemo(
    () => [
      { title: '登记时间', dataIndex: 'createdAt', width: 170, render: (v?: string) => formatDateTime(v) },
      { title: '访客车牌', dataIndex: 'plateNo', width: 130, render: (v?: string) => v || '-' },
      { title: '业主', dataIndex: 'ownerName', width: 120, render: (v?: string) => v || '-' },
      { title: '手机号', dataIndex: 'ownerMobile', width: 130, render: (v?: string) => v || '-' },
      { title: '预约开始', dataIndex: 'reserveStartAt', width: 170, render: (v?: string) => formatDateTime(v) },
      { title: '预约结束', dataIndex: 'reserveEndAt', width: 170, render: (v?: string) => formatDateTime(v) },
      { title: '状态', dataIndex: 'status', width: 110, render: (v?: string) => reservationStatusTag(v) },
      { title: '备注', dataIndex: 'noteText', render: (v?: string) => v || '-' },
      {
        title: '操作',
        width: 140,
        render: (_: unknown, row: ParkingReservationItem) => {
          if ((row.status || '').toUpperCase() !== 'PENDING') {
            return '-';
          }
          return (
            <Space size={6}>
              <Button
                size="small"
                type="link"
                onClick={async () => {
                  try {
                    await adminReviewParkingReservation(row.id, { status: 'APPROVED' });
                    msgApi.success('已通过该访客车辆登记');
                    await loadReservations();
                  } catch (error) {
                    msgApi.error((error as Error).message || '操作失败');
                  }
                }}
              >
                通过
              </Button>
              <Button
                size="small"
                type="link"
                danger
                onClick={async () => {
                  try {
                    await adminReviewParkingReservation(row.id, { status: 'REJECTED' });
                    msgApi.success('已驳回该访客车辆登记');
                    await loadReservations();
                  } catch (error) {
                    msgApi.error((error as Error).message || '操作失败');
                  }
                }}
              >
                驳回
              </Button>
            </Space>
          );
        },
      },
    ],
    [msgApi, reservationPage, reservationPageSize, reservationPlate, reservationStatus],
  );

  return (
    <div className="page-stack admin-list-console parking-console parking-ops-console">
      {contextHolder}
      <Card variant="borderless" className="parking-stats-card parking-ops-stats-card">
        <Space size={18} wrap>
          <Statistic title="订单总数" value={finance?.orderCount || 0} />
          <Statistic title="已支付订单" value={finance?.paidOrderCount || 0} />
          <Statistic title="累计实收(元)" value={finance?.totalIncome || 0} precision={2} />
          <Statistic title="待收金额(元)" value={finance?.unpaidAmount || 0} precision={2} />
        </Space>
      </Card>

      <Card variant="borderless" className="staff-filter-card">
        <Space wrap>
          <DatePicker value={from} onChange={setFrom} placeholder="开始时间" />
          <DatePicker value={to} onChange={setTo} placeholder="结束时间" />
          <Button type="primary" onClick={() => void load()} loading={loading}>
            刷新汇总
          </Button>
          <Button
            onClick={() => {
              exportRowsToExcel(
                `停车财务汇总_${dayjs().format('YYYY-MM-DD')}`,
                ['统计开始', '统计结束', '订单总数', '已支付订单', '累计实收(元)', '待收金额(元)'],
                [[finance?.from || '-', finance?.to || '-', finance?.orderCount || 0, finance?.paidOrderCount || 0, finance?.totalIncome || 0, finance?.unpaidAmount || 0]],
              );
            }}
          >
            导出汇总
          </Button>
        </Space>
      </Card>

      <Card variant="borderless" className="staff-table-card parking-ops-reservation-card" title="访客车辆登记">
        <Space wrap style={{ marginBottom: 12 }}>
          <Input.Search
            allowClear
            placeholder="按车牌搜索"
            style={{ width: 240 }}
            onSearch={(value) => {
              setReservationPlate(value);
              void loadReservations(1, reservationPageSize, value, reservationStatus);
            }}
          />
          <Select
            style={{ width: 140 }}
            value={reservationStatus}
            options={[
              { label: '全部状态', value: 'ALL' },
              { label: '待处理', value: 'PENDING' },
              { label: '已通过', value: 'APPROVED' },
              { label: '已驳回', value: 'REJECTED' },
              { label: '已取消', value: 'CANCELLED' },
            ]}
            onChange={(value) => {
              setReservationStatus(value);
              void loadReservations(1, reservationPageSize, reservationPlate, value);
            }}
          />
          <Button onClick={() => void loadReservations()} loading={reservationLoading}>
            刷新登记
          </Button>
        </Space>
        <Table
          rowKey="id"
          loading={reservationLoading}
          columns={reservationColumns}
          dataSource={reservationRows}
          pagination={{
            current: reservationPage,
            pageSize: reservationPageSize,
            total: reservationTotal,
            showSizeChanger: true,
            showQuickJumper: true,
            showTotal: (v) => `共 ${v} 条`,
            onChange: (nextPage, nextSize) => void loadReservations(nextPage, nextSize),
          }}
        />
      </Card>

      <Card
        variant="borderless"
        className="staff-table-card parking-ops-rule-card"
        title="收费规则"
        extra={
          <Button
            type="primary"
            onClick={() => {
              setEditingRule(null);
              ruleForm.resetFields();
              ruleForm.setFieldsValue({ ruleType: 'TEMP', enabled: true });
              setRuleModalOpen(true);
            }}
          >
            新增规则
          </Button>
        }
      >
        <Table rowKey="id" loading={loading} columns={feeRuleColumns} dataSource={feeRules} pagination={false} />
      </Card>

      <Card
        variant="borderless"
        className="staff-table-card parking-ops-campaign-card"
        title="优惠活动"
        extra={
          <Button
            type="primary"
            onClick={() => {
              setEditingCampaign(null);
              campaignForm.resetFields();
              campaignForm.setFieldsValue({ discountType: 'AMOUNT', enabled: true });
              setCampaignModalOpen(true);
            }}
          >
            新增活动
          </Button>
        }
      >
        <Table rowKey="id" loading={loading} columns={campaignColumns} dataSource={campaigns} pagination={false} />
      </Card>

      <Modal
        title={editingRule ? '编辑收费规则' : '新增收费规则'}
        open={ruleModalOpen}
        onCancel={() => setRuleModalOpen(false)}
        onOk={() => ruleForm.submit()}
        destroyOnClose
      >
        <Form
          form={ruleForm}
          layout="vertical"
          onFinish={async (values) => {
            try {
              await adminSaveParkingFeeRule({
                id: editingRule?.id,
                ruleName: values.ruleName,
                ruleType: values.ruleType,
                priceAmount: Number(values.priceAmount),
                unitText: values.unitText,
                enabled: values.enabled,
                remark: values.remark,
              });
              msgApi.success('收费规则保存成功');
              setRuleModalOpen(false);
              await load();
            } catch (error) {
              msgApi.error((error as Error).message || '保存失败');
            }
          }}
        >
          <Form.Item name="ruleName" label="规则名称" rules={[{ required: true, message: '请输入规则名称' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="ruleType" label="规则类型" rules={[{ required: true, message: '请选择规则类型' }]}>
            <Select options={[{ label: '临停', value: 'TEMP' }, { label: '月卡', value: 'MONTHLY' }, { label: 'VIP', value: 'VIP' }]} />
          </Form.Item>
          <Form.Item name="priceAmount" label="金额(元)" rules={[{ required: true, message: '请输入金额' }]}>
            <InputNumber min={0} precision={2} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="unitText" label="单位说明">
            <Input placeholder="例如：每小时/每月" />
          </Form.Item>
          <Form.Item name="enabled" label="状态" rules={[{ required: true }]}>
            <Select options={[{ label: '启用', value: true }, { label: '停用', value: false }]} />
          </Form.Item>
          <Form.Item name="remark" label="备注">
            <Input.TextArea rows={3} />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title={editingCampaign ? '编辑优惠活动' : '新增优惠活动'}
        open={campaignModalOpen}
        onCancel={() => setCampaignModalOpen(false)}
        onOk={() => campaignForm.submit()}
        destroyOnClose
      >
        <Form
          form={campaignForm}
          layout="vertical"
          onFinish={async (values) => {
            try {
              await adminSaveParkingDiscountCampaign({
                id: editingCampaign?.id,
                campaignName: values.campaignName,
                discountType: values.discountType,
                discountValue: Number(values.discountValue),
                minAmount: values.minAmount === undefined ? undefined : Number(values.minAmount),
                startAt: values.startAt.toISOString(),
                endAt: values.endAt.toISOString(),
                enabled: values.enabled,
                remark: values.remark,
              });
              msgApi.success('优惠活动保存成功');
              setCampaignModalOpen(false);
              await load();
            } catch (error) {
              msgApi.error((error as Error).message || '保存失败');
            }
          }}
        >
          <Form.Item name="campaignName" label="活动名称" rules={[{ required: true, message: '请输入活动名称' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="discountType" label="优惠类型" rules={[{ required: true, message: '请选择优惠类型' }]}>
            <Select options={[{ label: '立减', value: 'AMOUNT' }, { label: '折扣(%)', value: 'PERCENT' }]} />
          </Form.Item>
          <Form.Item name="discountValue" label="优惠值" rules={[{ required: true, message: '请输入优惠值' }]}>
            <InputNumber min={0} precision={2} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="minAmount" label="门槛金额(可选)">
            <InputNumber min={0} precision={2} style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="startAt" label="开始时间" rules={[{ required: true, message: '请选择开始时间' }]}>
            <DatePicker showTime style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="endAt" label="结束时间" rules={[{ required: true, message: '请选择结束时间' }]}>
            <DatePicker showTime style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="enabled" label="状态" rules={[{ required: true }]}>
            <Select options={[{ label: '启用', value: true }, { label: '停用', value: false }]} />
          </Form.Item>
          <Form.Item name="remark" label="备注">
            <Input.TextArea rows={3} />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
