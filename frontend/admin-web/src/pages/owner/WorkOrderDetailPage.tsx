import {
  Button,
  Card,
  Descriptions,
  Drawer,
  Form,
  Input,
  List,
  message,
  Modal,
  Rate,
  Space,
  Tag,
  Timeline,
  Typography,
} from 'antd';
import dayjs from 'dayjs';
import { useEffect, useMemo, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { createImSession, getImMessages, sendImMessage } from '../../api/im';
import type { ImMessage, WorkOrder, WorkOrderTimelineItem } from '../../api/types';
import { appealWorkOrder, evaluateWorkOrder, getWorkOrder, getWorkOrderTimeline } from '../../api/workOrder';
import { readSession } from '../../session';

const { Title, Text } = Typography;
const { TextArea } = Input;

const STATUS_MAP: Record<string, { label: string; color: string }> = {
  PENDING: { label: '待处理', color: 'orange' },
  ASSIGNED: { label: '已指派', color: 'blue' },
  IN_PROGRESS: { label: '处理中', color: 'cyan' },
  COMPLETED: { label: '已完成', color: 'green' },
  CLOSED: { label: '已关闭', color: 'default' },
};

function formatDateTime(value?: string) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss') : '-';
}

export function WorkOrderDetailPage() {
  const session = readSession();
  const currentUserId = session?.userId || 0;
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const [msgApi, contextHolder] = message.useMessage();

  const [loading, setLoading] = useState(true);
  const [order, setOrder] = useState<WorkOrder | null>(null);
  const [timeline, setTimeline] = useState<WorkOrderTimelineItem[]>([]);

  const [imMessages, setImMessages] = useState<ImMessage[]>([]);
  const [imDrawerOpen, setImDrawerOpen] = useState(false);
  const [sessionId, setSessionId] = useState<number | null>(null);
  const [newMessage, setNewMessage] = useState('');

  const [evaluateModalOpen, setEvaluateModalOpen] = useState(false);
  const [appealModalOpen, setAppealModalOpen] = useState(false);
  const [evalForm] = Form.useForm();
  const [appealForm] = Form.useForm();

  const imReadOnly = useMemo(
    () => !order || order.status === 'COMPLETED' || order.status === 'CLOSED',
    [order],
  );

  useEffect(() => {
    const loadData = async () => {
      if (!id) return;
      setLoading(true);
      try {
        const orderId = Number(id);
        const [orderData, timelineData] = await Promise.all([getWorkOrder(orderId), getWorkOrderTimeline(orderId)]);
        setOrder(orderData);
        setTimeline(timelineData || []);
      } catch {
        msgApi.error('加载失败');
      } finally {
        setLoading(false);
      }
    };
    void loadData();
  }, [id, msgApi]);

  const handleOpenChat = async () => {
    if (!order) return;
    try {
      const sessionData = await createImSession(order.id);
      setSessionId(sessionData.id);
      const msgs = await getImMessages(sessionData.id);
      setImMessages(msgs || []);
      setImDrawerOpen(true);
    } catch {
      msgApi.error('打开在线沟通失败');
    }
  };

  const handleSendMessage = async () => {
    if (!sessionId || !newMessage.trim()) return;
    if (imReadOnly) {
      msgApi.warning('工单已完工或关闭，不能继续在线沟通');
      return;
    }
    try {
      const msg = await sendImMessage(sessionId, {
        senderId: currentUserId || 0,
        msgType: 'TEXT',
        content: newMessage.trim(),
      });
      setImMessages((prev) => [...prev, msg]);
      setNewMessage('');
    } catch {
      msgApi.error('发送失败');
    }
  };

  const handleEvaluate = async () => {
    if (!order) return;
    try {
      const values = await evalForm.validateFields();
      await evaluateWorkOrder(order.id, {
        ownerId: order.ownerId || currentUserId || 0,
        star: values.star,
        commentText: values.commentText,
      });
      msgApi.success('评价成功');
      setEvaluateModalOpen(false);
    } catch {
      msgApi.error('评价失败');
    }
  };

  const handleAppeal = async () => {
    if (!order) return;
    try {
      const values = await appealForm.validateFields();
      await appealWorkOrder(order.id, {
        ownerId: order.ownerId || currentUserId || 0,
        reason: values.reason,
      });
      msgApi.success('申诉已提交');
      setAppealModalOpen(false);
    } catch {
      msgApi.error('提交失败');
    }
  };

  if (loading || !order) {
    return null;
  }

  return (
    <div className="work-order-detail-page">
      {contextHolder}
      <Card bordered={false} className="detail-card">
        <div className="detail-header">
          <Title level={4} style={{ margin: 0 }}>{order.code || '-'}</Title>
          <Tag color={STATUS_MAP[order.status]?.color}>{STATUS_MAP[order.status]?.label || order.status}</Tag>
        </div>

        <Descriptions column={1} size="small" colon className="detail-descriptions">
          <Descriptions.Item label="问题类型">{order.category || '-'}</Descriptions.Item>
          <Descriptions.Item label="位置">{order.locationText || '-'}</Descriptions.Item>
          <Descriptions.Item label="问题描述">{order.contentText || '-'}</Descriptions.Item>
          <Descriptions.Item label="提交时间">{formatDateTime(order.createdAt)}</Descriptions.Item>
          {order.completedAt ? <Descriptions.Item label="完成时间">{formatDateTime(order.completedAt)}</Descriptions.Item> : null}
        </Descriptions>

        <div className="detail-actions">
          <Space>
            <Button onClick={handleOpenChat}>在线沟通</Button>
            {order.status === 'COMPLETED' ? <Button type="primary" onClick={() => setEvaluateModalOpen(true)}>评价</Button> : null}
            {order.status === 'CLOSED' ? <Button onClick={() => setAppealModalOpen(true)}>申诉</Button> : null}
            <Button onClick={() => navigate(-1)}>返回</Button>
          </Space>
        </div>

        <div className="detail-timeline">
          <Title level={5}>处理记录</Title>
          <Timeline
            mode="left"
            items={timeline.map((item) => ({
              color: item.actionType === 'COMPLETE' ? 'green' : 'blue',
              children: (
                <div className="timeline-card">
                  <div className="timeline-card-head">
                    <Text strong>{item.operatorName || '-'}</Text>
                    <Text type="secondary" style={{ fontSize: 12 }}>{formatDateTime(item.createdAt)}</Text>
                  </div>
                  <Text>{item.contentText || '-'}</Text>
                  <Text type="secondary" style={{ fontSize: 12 }}>动作：{item.actionType || '-'}</Text>
                </div>
              ),
            }))}
          />
        </div>
      </Card>

      <Drawer title="在线沟通" placement="right" width={420} open={imDrawerOpen} onClose={() => setImDrawerOpen(false)}>
        <div className="im-chat">
          <List
            dataSource={imMessages}
            renderItem={(msg) => (
              <List.Item className={`im-message ${msg.senderId === (currentUserId || 0) ? 'im-message-self' : ''}`}>
                <div className="im-message-content">
                  <Text>{msg.content || '-'}</Text>
                </div>
              </List.Item>
            )}
          />
          <div className="im-input">
            <Input.Search
              disabled={imReadOnly}
              placeholder={imReadOnly ? '工单已完工或关闭，不能继续在线沟通' : '输入消息'}
              value={newMessage}
              onChange={(e) => setNewMessage(e.target.value)}
              onSearch={handleSendMessage}
              enterButton="发送"
            />
          </div>
        </div>
      </Drawer>

      <Modal title="评价" open={evaluateModalOpen} onOk={handleEvaluate} onCancel={() => setEvaluateModalOpen(false)}>
        <Form form={evalForm} layout="vertical">
          <Form.Item name="star" label="满意度" rules={[{ required: true, message: '请选择评分' }]}>
            <Rate />
          </Form.Item>
          <Form.Item name="commentText" label="评价内容">
            <TextArea rows={3} placeholder="请输入评价内容" />
          </Form.Item>
        </Form>
      </Modal>

      <Modal title="申诉" open={appealModalOpen} onOk={handleAppeal} onCancel={() => setAppealModalOpen(false)}>
        <Form form={appealForm} layout="vertical">
          <Form.Item name="reason" label="申诉原因" rules={[{ required: true, message: '请输入申诉原因' }]}>
            <TextArea rows={4} placeholder="请详细说明申诉原因" />
          </Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
