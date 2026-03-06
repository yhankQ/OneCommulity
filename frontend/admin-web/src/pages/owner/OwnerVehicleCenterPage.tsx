import { Button, Card, DatePicker, Form, Input, Modal, Space, Table, Tag, message } from 'antd';
import dayjs, { Dayjs } from 'dayjs';
import { useEffect, useMemo, useState } from 'react';
import {
  ownerDeleteVehicle,
  ownerFeeOrders,
  ownerListVehicles,
  ownerParkingRecords,
  ownerPayFeeOrder,
  ownerRegisterVehicle,
  ownerRegisterVisitor,
  ownerUnbindVehicle,
  ownerUpdateVehicle,
} from '../../api/vehicle';
import type { ParkingFeeOrderItem, ParkingRecordItem, VehicleItem } from '../../api/types';
import { friendlyTime } from '../../utils/time';

interface Props {
  ownerId: number;
}

type VisitorFormValues = {
  plateNo: string;
  reserveRange: [Dayjs, Dayjs];
  noteText?: string;
};

function vehicleStatusTag(status?: string) {
  if (status === 'APPROVED') return <Tag color="success">已通过</Tag>;
  if (status === 'REJECTED') return <Tag color="error">已驳回</Tag>;
  if (status === 'PENDING_MATERIAL') return <Tag color="orange">待补充材料</Tag>;
  return <Tag color="gold">待审核</Tag>;
}

function payStatusLabel(status?: string) {
  return status === 'PAID' ? '已支付' : '未支付';
}

export function OwnerVehicleCenterPage({ ownerId }: Props) {
  const [msgApi, contextHolder] = message.useMessage();
  const [vehicles, setVehicles] = useState<VehicleItem[]>([]);
  const [records, setRecords] = useState<ParkingRecordItem[]>([]);
  const [feeOrders, setFeeOrders] = useState<ParkingFeeOrderItem[]>([]);
  const [vehicleOpen, setVehicleOpen] = useState(false);
  const [visitorOpen, setVisitorOpen] = useState(false);
  const [editing, setEditing] = useState<VehicleItem | null>(null);
  const [vehicleForm] = Form.useForm();
  const [visitorForm] = Form.useForm<VisitorFormValues>();

  const load = async () => {
    try {
      const [vehicleRes, recordRes, feeRes] = await Promise.all([
        ownerListVehicles(ownerId),
        ownerParkingRecords(ownerId),
        ownerFeeOrders(ownerId),
      ]);
      setVehicles(vehicleRes || []);
      setRecords(recordRes || []);
      setFeeOrders(feeRes || []);
    } catch (error) {
      msgApi.error((error as Error).message || '加载车辆数据失败');
    }
  };

  useEffect(() => {
    void load();
  }, [ownerId]);

  const vehicleColumns = useMemo(
    () => [
      { title: '车牌号', dataIndex: 'plateNo', width: 130, render: (v?: string) => v || '-' },
      { title: '品牌', dataIndex: 'brand', width: 120, render: (v?: string) => v || '-' },
      { title: '车型', dataIndex: 'model', width: 120, render: (v?: string) => v || '-' },
      { title: '颜色', dataIndex: 'color', width: 100, render: (v?: string) => v || '-' },
      {
        title: '审核状态',
        dataIndex: 'status',
        width: 120,
        render: (v?: string) => vehicleStatusTag(v),
      },
      { title: '绑定车位', dataIndex: 'boundSpaceId', width: 100, render: (v?: number) => v || '-' },
      {
        title: '操作',
        width: 260,
        render: (_: unknown, row: VehicleItem) => (
          <Space size={4}>
            <Button
              size="small"
              onClick={() => {
                setEditing(row);
                vehicleForm.setFieldsValue(row);
                setVehicleOpen(true);
              }}
            >
              编辑
            </Button>
            <Button
              size="small"
              onClick={async () => {
                try {
                  await ownerUnbindVehicle(row.id, ownerId);
                  msgApi.success('解绑成功');
                  await load();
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
                  await ownerDeleteVehicle(row.id, ownerId);
                  msgApi.success('删除成功');
                  await load();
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
    [msgApi, ownerId],
  );

  return (
    <div className="page-stack">
      {contextHolder}
      <Card variant="borderless">
        <Space>
          <Button
            type="primary"
            onClick={() => {
              setEditing(null);
              vehicleForm.resetFields();
              setVehicleOpen(true);
            }}
          >
            新增车辆
          </Button>
          <Button
            onClick={() => {
              visitorForm.resetFields();
              setVisitorOpen(true);
            }}
          >
            登记访客车辆
          </Button>
        </Space>
      </Card>

      <Card variant="borderless" title="我的车辆">
        <Table rowKey="id" columns={vehicleColumns} dataSource={vehicles} pagination={false} />
      </Card>

      <Card variant="borderless" title="停车记录">
        <Table
          rowKey="id"
          dataSource={records}
          pagination={{ pageSize: 8 }}
          columns={[
            { title: '车牌号', dataIndex: 'plateNo', width: 130, render: (v?: string) => v || '-' },
            { title: '入场时间', dataIndex: 'entryAt', width: 170, render: (v?: string) => friendlyTime(v) },
            {
              title: '出场时间',
              dataIndex: 'exitAt',
              width: 180,
              render: (v?: string) => (v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-'),
            },
            { title: '时长(分钟)', dataIndex: 'durationMinutes', width: 110, render: (v?: number) => v ?? '-' },
            { title: '费用(元)', dataIndex: 'feeAmount', width: 100, render: (v?: number) => v ?? '-' },
            {
              title: '支付状态',
              dataIndex: 'payStatus',
              width: 100,
              render: (v?: string) => payStatusLabel(v),
            },
          ]}
        />
      </Card>

      <Card variant="borderless" title="停车费账单">
        <Table
          rowKey="id"
          dataSource={feeOrders}
          pagination={{ pageSize: 8 }}
          columns={[
            { title: '订单号', dataIndex: 'orderNo', width: 180, render: (v?: string) => v || '-' },
            { title: '类型', dataIndex: 'orderType', width: 100, render: (v?: string) => v || '-' },
            { title: '金额(元)', dataIndex: 'amount', width: 100, render: (v?: number) => v ?? '-' },
            { title: '状态', dataIndex: 'status', width: 100, render: (v?: string) => (v === 'PAID' ? '已支付' : '待支付') },
            {
              title: '截止时间',
              dataIndex: 'dueAt',
              width: 180,
              render: (v?: string) => (v ? dayjs(v).format('YYYY-MM-DD HH:mm:ss') : '-'),
            },
            {
              title: '操作',
              width: 120,
              render: (_: unknown, row: ParkingFeeOrderItem) => (
                <Button
                  size="small"
                  type="primary"
                  disabled={row.status === 'PAID'}
                  onClick={async () => {
                    try {
                      await ownerPayFeeOrder(row.id, ownerId);
                      msgApi.success('支付成功');
                      await load();
                    } catch (error) {
                      msgApi.error((error as Error).message || '支付失败');
                    }
                  }}
                >
                  立即缴费
                </Button>
              ),
            },
          ]}
        />
      </Card>

      <Modal
        title={editing ? '编辑车辆' : '新增车辆'}
        open={vehicleOpen}
        onCancel={() => setVehicleOpen(false)}
        onOk={() => vehicleForm.submit()}
        destroyOnClose
      >
        <Form
          form={vehicleForm}
          layout="vertical"
          onFinish={async (values) => {
            try {
              if (editing) {
                await ownerUpdateVehicle(editing.id, {
                  ownerId,
                  brand: values.brand,
                  model: values.model,
                  color: values.color,
                  houseNo: values.houseNo,
                });
              } else {
                await ownerRegisterVehicle({
                  ownerId,
                  plateNo: values.plateNo,
                  brand: values.brand,
                  model: values.model,
                  color: values.color,
                  houseNo: values.houseNo,
                });
              }
              msgApi.success('保存成功');
              setVehicleOpen(false);
              await load();
            } catch (error) {
              msgApi.error((error as Error).message || '保存失败');
            }
          }}
        >
          {!editing ? (
            <Form.Item name="plateNo" label="车牌号" rules={[{ required: true, message: '请输入车牌号' }]}>
              <Input />
            </Form.Item>
          ) : null}
          <Form.Item name="brand" label="品牌"><Input /></Form.Item>
          <Form.Item name="model" label="车型"><Input /></Form.Item>
          <Form.Item name="color" label="颜色"><Input /></Form.Item>
          <Form.Item name="houseNo" label="房号"><Input /></Form.Item>
        </Form>
      </Modal>

      <Modal
        title="登记访客车辆"
        open={visitorOpen}
        onCancel={() => setVisitorOpen(false)}
        onOk={() => visitorForm.submit()}
        destroyOnClose
      >
        <Form
          form={visitorForm}
          layout="vertical"
          onFinish={async (values) => {
            try {
              const [start, end] = values.reserveRange;
              await ownerRegisterVisitor({
                ownerId,
                plateNo: values.plateNo,
                reserveStartAt: start.toISOString(),
                reserveEndAt: end.toISOString(),
                noteText: values.noteText,
              });
              msgApi.success('访客车辆登记成功');
              setVisitorOpen(false);
            } catch (error) {
              msgApi.error((error as Error).message || '登记失败');
            }
          }}
        >
          <Form.Item name="plateNo" label="访客车牌号" rules={[{ required: true, message: '请输入车牌号' }]}>
            <Input />
          </Form.Item>
          <Form.Item name="reserveRange" label="预约时段" rules={[{ required: true, message: '请选择预约时段' }]}>
            <DatePicker.RangePicker showTime style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="noteText" label="备注"><Input.TextArea rows={3} /></Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
