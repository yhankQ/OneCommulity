import { Card, Carousel, Col, Empty, List, Row, Tag, Typography } from 'antd';
import dayjs from 'dayjs';
import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { listNoticeHistory } from '../../api/notices';
import { listWorkOrders } from '../../api/workOrder';
import type { NoticeHistoryItem, WorkOrder, WorkOrderStatus } from '../../api/types';

const { Title, Text, Paragraph } = Typography;

const STATUS_MAP: Record<WorkOrderStatus, { label: string; color: string }> = {
  PENDING: { label: '待处理', color: 'orange' },
  ASSIGNED: { label: '已指派', color: 'blue' },
  IN_PROGRESS: { label: '处理中', color: 'cyan' },
  COMPLETED: { label: '已完成', color: 'green' },
  CLOSED: { label: '已关闭', color: 'default' },
};

export function OwnerHomePage() {
  const navigate = useNavigate();
  const [notices, setNotices] = useState<NoticeHistoryItem[]>([]);
  const [workOrders, setWorkOrders] = useState<WorkOrder[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const loadData = async () => {
      setLoading(true);
      try {
        const [noticesData, ordersData] = await Promise.all([
          listNoticeHistory({ status: 'PUBLISHED' }),
          listWorkOrders({ page: 0, size: 5 }),
        ]);
        setNotices(noticesData.slice(0, 5));
        setWorkOrders(ordersData.content || []);
      } catch (error) {
        console.error('加载首页数据失败', error);
      } finally {
        setLoading(false);
      }
    };
    void loadData();
  }, []);

  const myOrders = workOrders;

  return (
    <div className="owner-home">
      <Row gutter={[20, 20]}>
        <Col xs={24} lg={14}>
          <Card title="公告通知" bordered={false} className="notice-card">
            {notices.length === 0 ? (
              <Empty description="暂无公告" />
            ) : (
              <Carousel autoplay dots={{ className: 'notice-dots' }}>
                {notices.map((notice) => (
                  <div key={notice.id} className="notice-carousel-item">
                    <div className="notice-carousel-content">
                      <div className="notice-carousel-header">
                        {notice.pinned && <Tag color="red">置顶</Tag>}
                        {notice.level === 'URGENT' && <Tag color="orange">紧急</Tag>}
                        <Title level={5} style={{ margin: 0 }}>
                          {notice.title || '-'}
                        </Title>
                      </div>
                      <Paragraph ellipsis={{ rows: 2 }} className="notice-carousel-text" style={{ marginBottom: 0 }}>
                        {(notice.contentRich || '-').replace(/<[^>]*>/g, '')}
                      </Paragraph>
                    </div>
                  </div>
                ))}
              </Carousel>
            )}
          </Card>

          <Card title="我的工单" bordered={false} className="orders-card" extra={<a onClick={() => navigate('/owner/orders')}>查看全部</a>}>
            {myOrders.length === 0 ? (
              <Empty description="暂无工单" />
            ) : (
              <List
                loading={loading}
                dataSource={myOrders}
                renderItem={(order) => (
                  <List.Item className="order-item" onClick={() => navigate(`/owner/orders/${order.id}`)}>
                    <div className="order-item-content">
                      <div className="order-item-header">
                        <Text strong>{order.code || '-'}</Text>
                        <Tag color={STATUS_MAP[order.status]?.color}>{STATUS_MAP[order.status]?.label || order.status}</Tag>
                      </div>
                      <Paragraph ellipsis={{ rows: 1 }} style={{ marginBottom: 0 }}>
                        {order.contentText || '-'}
                      </Paragraph>
                      <Text type="secondary" style={{ fontSize: 12 }}>
                        {order.createdAt ? dayjs(order.createdAt).format('YYYY-MM-DD') : '-'}
                      </Text>
                    </div>
                  </List.Item>
                )}
              />
            )}
          </Card>
        </Col>

        <Col xs={24} lg={10}>
          <Card title="快捷入口" bordered={false} className="quick-entry-card">
            <div className="quick-entry-grid">
              <div className="quick-entry-item" onClick={() => navigate('/owner/submit')}>
                <div className="quick-entry-icon">+</div>
                <Text>我要报事</Text>
              </div>
              <div className="quick-entry-item" onClick={() => navigate('/owner/orders')}>
                <div className="quick-entry-icon">单</div>
                <Text>我的工单</Text>
              </div>
              <div className="quick-entry-item" onClick={() => navigate('/owner/notices')}>
                <div className="quick-entry-icon">告</div>
                <Text>公告通知</Text>
              </div>
              <div className="quick-entry-item" onClick={() => navigate('/owner/profile')}>
                <div className="quick-entry-icon">我</div>
                <Text>个人信息</Text>
              </div>
            </div>
          </Card>

          <Card title="工单进度" bordered={false} className="progress-card">
            <div className="progress-stats">
              <div className="progress-stat">
                <div className="progress-stat-value">{workOrders.filter((o) => o.status === 'PENDING').length}</div>
                <div className="progress-stat-label">待处理</div>
              </div>
              <div className="progress-stat">
                <div className="progress-stat-value">{workOrders.filter((o) => o.status === 'IN_PROGRESS').length}</div>
                <div className="progress-stat-label">处理中</div>
              </div>
              <div className="progress-stat">
                <div className="progress-stat-value">{workOrders.filter((o) => o.status === 'COMPLETED').length}</div>
                <div className="progress-stat-label">已完成</div>
              </div>
            </div>
          </Card>
        </Col>
      </Row>
    </div>
  );
}
