import {
  Button,
  Card,
  Col,
  DatePicker,
  Descriptions,
  Drawer,
  Input,
  Row,
  Select,
  Space,
  Statistic,
  Table,
  Tabs,
  Tag,
  Timeline,
  Typography,
  message,
} from 'antd';
import dayjs, { type Dayjs } from 'dayjs';
import { useEffect, useMemo, useState } from 'react';
import {
  getAuditDiff,
  getAuditReplay,
  getAuditEventDetail,
  getAuditSummary,
  listAuditEvents,
  listAuditLoginEvents,
  listAuditRiskAlerts,
  updateAuditRiskAlert,
} from '../api/audit';
import type { AuditDiffEntry, AuditEventItem, AuditLoginEventItem, AuditReplayNode, AuditRiskAlertItem, AuditSummary } from '../api/types';
import { exportRowsToExcel } from '../utils/excel';

const { RangePicker } = DatePicker;
const { Text } = Typography;

const MODULE_LABEL: Record<string, string> = {
  AUTH: '认证',
  STAFF: '人员',
  ROLE: '角色',
  DEPARTMENT: '部门',
  WORK_ORDER: '工单',
  NOTICE: '公告',
  EVAL_TAG: '评价标签',
  SCHEDULING: '排班',
};

const RESULT_LABEL: Record<string, string> = {
  SUCCESS: '成功',
  FAIL: '失败',
  LOCKED: '锁定',
};

const RISK_LABEL: Record<string, string> = {
  LOW: '低',
  MEDIUM: '中',
  HIGH: '高',
  CRITICAL: '严重',
};

const ALERT_STATUS_LABEL: Record<string, string> = {
  OPEN: '待处理',
  IGNORED: '已忽略',
  RESOLVED: '已处理',
};

const TARGET_TYPE_LABEL: Record<string, string> = {
  USER: '用户',
  ROLE: '角色',
  DEPARTMENT: '部门',
  WORK_ORDER: '工单',
  NOTICE: '公告',
  TAG: '标签',
  SHIFT: '班次',
  SHIFT_TEMPLATE: '班次模板',
  SCHEDULE_RULE: '排班规则',
  HOLIDAY: '节假日',
  SCHEDULE: '排班',
  SWAP_REQUEST: '调班申请',
  ATTENDANCE: '考勤',
  LEAVE: '请假',
};

const AUDIT_ACTION_LABEL: Record<string, string> = {
  LOGIN: '登录',
  LOGIN_SUCCESS: '登录成功',
  LOGIN_FAIL: '登录失败',
  LOGOUT: '退出登录',

  CREATE: '创建',
  UPDATE: '更新',
  DELETE: '删除',
  EXPORT: '导出',
  STATUS_CHANGE: '状态变更',

  CLAIM: '认领',
  ASSIGN: '指派',
  BATCH_ASSIGN: '批量指派',
  PROCESS: '处理',
  COMPLETE: '完成',
  EVALUATE: '评价',
  EDIT_EVALUATION: '修改评价',

  SHIFT_SAVE: '保存班次',
  SHIFT_TEMPLATE_SAVE: '保存班次模板',
  SCHEDULE_RULE_SAVE: '保存排班规则',
  HOLIDAY_SAVE: '保存节假日',
  SCHEDULE_ASSIGN: '排班',
  SCHEDULE_BATCH_ASSIGN: '批量排班',
  SCHEDULE_OVERTIME_MARK: '标记加班',
  SCHEDULE_COPY_WEEK: '复制周排班',
  SCHEDULE_LOCK: '历史排班锁定',
  SWAP_REQUEST: '提交调班申请',
  SWAP_REVIEW: '调班审批',
  ATTENDANCE_CHECK_IN: '上班打卡',
  ATTENDANCE_CHECK_OUT: '下班打卡',
  LEAVE_SUBMIT: '提交请假',
  LEAVE_REVIEW: '请假审批',

  DRAFT: '保存草稿',
  PUBLISH: '发布',
  REVOKE: '撤回',
  REPUBLISH: '重发',
  CLONE: '克隆',
};

const LOGIN_TYPE_LABEL: Record<string, string> = {
  PASSWORD: '密码登录',
  WECHAT: '微信登录',
  CODE: '验证码登录',
};

const RISK_RULE_LABEL: Record<string, string> = {
  AUTH_BRUTE_FORCE: '暴力破解风险',
  AUTH_SUSPICIOUS_IP: '异常 IP 风险',
};

const ACTOR_ROLE_LABEL: Record<string, string> = {
  ADMIN: '管理员',
  MANAGER: '物业经理',
  STAFF: '物业员工',
  OWNER: '业主',
  SUPER_ADMIN: '超级管理员',
};

const MODULE_OPTIONS = Object.entries(MODULE_LABEL).map(([value, label]) => ({ value, label }));
const RESULT_OPTIONS = Object.entries(RESULT_LABEL).map(([value, label]) => ({ value, label }));
const RISK_OPTIONS = Object.entries(RISK_LABEL).map(([value, label]) => ({ value, label }));

function formatTimeMs(value?: string) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm:ss.SSS') : '-';
}

function labelOf(map: Record<string, string>, value?: string, fallback = '未知') {
  if (!value) {
    return '-';
  }
  return map[value] || fallback;
}

function targetNameLabel(value?: string) {
  if (!value) return '';
  if (value === 'copyWeek') return '按周复制';
  if (value === 'batch' || value === 'BATCH') return '批量操作';
  if (value === 'STAFF_LIST') return '员工列表';
  if (value === 'swap') return '调班申请';
  if (value === 'lock') return '历史锁定';
  if (/^NOTICE-\d+$/i.test(value)) return `公告#${value.split('-')[1]}`;
  if (/^WO-\d+$/i.test(value)) return `工单#${value.split('-')[1]}`;
  return value;
}

function targetDisplay(row: AuditEventItem) {
  const name = targetNameLabel(row.targetName);
  if (name) return name;
  if (row.targetId) {
    return `${labelOf(TARGET_TYPE_LABEL, row.targetType)}#${row.targetId}`;
  }
  return '-';
}

function prettyJson(value?: string) {
  if (!value) return '-';
  const text = String(value).trim();
  if (!text) return '-';
  try {
    const parsed = JSON.parse(text);
    return JSON.stringify(parsed, null, 2);
  } catch {
    return text;
  }
}

export function SystemLogPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const [activeTab, setActiveTab] = useState<'events' | 'login' | 'risk'>('events');
  const [range, setRange] = useState<[Dayjs, Dayjs] | null>(null);
  const [module, setModule] = useState<string>();
  const [result, setResult] = useState<string>();
  const [riskLevel, setRiskLevel] = useState<string>();
  const [keyword, setKeyword] = useState('');

  const [summary, setSummary] = useState<AuditSummary>({ totalEvents: 0, failedLoginCount: 0, highRiskCount: 0, todayHighRiskCount: 0 });

  const [events, setEvents] = useState<AuditEventItem[]>([]);
  const [eventTotal, setEventTotal] = useState(0);
  const [eventPage, setEventPage] = useState(1);
  const [eventSize, setEventSize] = useState(10);
  const [eventLoading, setEventLoading] = useState(false);

  const [loginEvents, setLoginEvents] = useState<AuditLoginEventItem[]>([]);
  const [loginTotal, setLoginTotal] = useState(0);
  const [loginPage, setLoginPage] = useState(1);
  const [loginSize, setLoginSize] = useState(10);
  const [loginLoading, setLoginLoading] = useState(false);

  const [alerts, setAlerts] = useState<AuditRiskAlertItem[]>([]);
  const [alertTotal, setAlertTotal] = useState(0);
  const [alertPage, setAlertPage] = useState(1);
  const [alertSize, setAlertSize] = useState(10);
  const [alertLoading, setAlertLoading] = useState(false);

  const [detail, setDetail] = useState<AuditEventItem | null>(null);
  const [detailOpen, setDetailOpen] = useState(false);
  const [replayNodes, setReplayNodes] = useState<AuditReplayNode[]>([]);
  const [diffEntries, setDiffEntries] = useState<AuditDiffEntry[]>([]);

  const query = useMemo(
    () => ({
      from: range?.[0]?.startOf('day').toISOString(),
      to: range?.[1]?.endOf('day').toISOString(),
      module,
      result,
      riskLevel,
      keyword: keyword.trim() || undefined,
    }),
    [range, module, result, riskLevel, keyword],
  );

  const loadSummary = async () => {
    try {
      setSummary(await getAuditSummary(query));
    } catch (e) {
      msgApi.error((e as Error).message || '加载统计失败');
    }
  };

  const loadEvents = async (page = eventPage, size = eventSize) => {
    setEventLoading(true);
    try {
      const data = await listAuditEvents({ ...query, page: page - 1, size });
      setEvents(data.content || []);
      setEventTotal(data.totalElements || 0);
      setEventPage(page);
      setEventSize(size);
    } catch (e) {
      msgApi.error((e as Error).message || '加载审计事件失败');
    } finally {
      setEventLoading(false);
    }
  };

  const loadLoginEvents = async (page = loginPage, size = loginSize) => {
    setLoginLoading(true);
    try {
      const data = await listAuditLoginEvents({
        from: query.from,
        to: query.to,
        result: result === 'SUCCESS' || result === 'FAIL' || result === 'LOCKED' ? result : undefined,
        page: page - 1,
        size,
      });
      setLoginEvents(data.content || []);
      setLoginTotal(data.totalElements || 0);
      setLoginPage(page);
      setLoginSize(size);
    } catch (e) {
      msgApi.error((e as Error).message || '加载登录事件失败');
    } finally {
      setLoginLoading(false);
    }
  };

  const loadAlerts = async (page = alertPage, size = alertSize) => {
    setAlertLoading(true);
    try {
      const data = await listAuditRiskAlerts({ from: query.from, to: query.to, riskLevel: query.riskLevel, page: page - 1, size });
      setAlerts(data.content || []);
      setAlertTotal(data.totalElements || 0);
      setAlertPage(page);
      setAlertSize(size);
    } catch (e) {
      msgApi.error((e as Error).message || '加载风险告警失败');
    } finally {
      setAlertLoading(false);
    }
  };

  useEffect(() => {
    void loadSummary();
    void loadEvents(1, eventSize);
    void loadLoginEvents(1, loginSize);
    void loadAlerts(1, alertSize);
  }, [query]);

  const resetFilters = () => {
    setRange(null);
    setModule(undefined);
    setResult(undefined);
    setRiskLevel(undefined);
    setKeyword('');
  };

  const openDetail = async (id: number) => {
    try {
      const detailData = await getAuditEventDetail(id);
      setDetail(detailData);
      const [replay, diff] = await Promise.all([
        getAuditReplay({
          traceId: detailData.traceId || undefined,
          actorId: detailData.actorId,
          module: detailData.module,
        }),
        getAuditDiff(id),
      ]);
      setReplayNodes(replay || []);
      setDiffEntries(diff || []);
      setDetailOpen(true);
    } catch (e) {
      msgApi.error((e as Error).message || '加载详情失败');
    }
  };

  const exportEvents = () => {
    exportRowsToExcel(
      `系统审计日志_${dayjs().format('YYYY-MM-DD')}`,
      ['时间', '模块', '事件', '动作', '操作人', '对象', '结果', '风险等级', 'IP', '浏览器', 'TraceId'],
      events.map((x) => [
        formatTimeMs(x.createdAt),
        labelOf(MODULE_LABEL, x.module),
        labelOf(AUDIT_ACTION_LABEL, x.eventType),
        labelOf(AUDIT_ACTION_LABEL, x.action),
        x.actorName || x.actorId || '-',
        targetDisplay(x),
        labelOf(RESULT_LABEL, x.result),
        labelOf(RISK_LABEL, x.riskLevel),
        x.ipAddress || '-',
        x.userAgent || '-',
        x.traceId || '-',
      ]),
    );
  };

  const exportLogins = () => {
    exportRowsToExcel(
      `登录事件日志_${dayjs().format('YYYY-MM-DD')}`,
      ['时间', '用户ID', '手机号', '登录方式', '结果', '失败原因', 'IP', '浏览器'],
      loginEvents.map((x) => [
        formatTimeMs(x.createdAt),
        x.userId || '-',
        x.mobile || '-',
        labelOf(LOGIN_TYPE_LABEL, x.loginType),
        labelOf(RESULT_LABEL, x.result),
        x.failureReason || '-',
        x.ipAddress || '-',
        x.userAgent || '-',
      ]),
    );
  };

  return (
    <Space direction="vertical" size={16} style={{ width: '100%' }}>
      {contextHolder}
      <Row gutter={16}>
        <Col xs={24} md={6}><Card><Statistic title="审计事件总数" value={summary.totalEvents} /></Card></Col>
        <Col xs={24} md={6}><Card><Statistic title="失败登录" value={summary.failedLoginCount} /></Card></Col>
        <Col xs={24} md={6}><Card><Statistic title="高风险事件" value={summary.highRiskCount} /></Card></Col>
        <Col xs={24} md={6}><Card><Statistic title="今日高危" value={summary.todayHighRiskCount} /></Card></Col>
      </Row>

      <Card>
        <Space wrap>
          <RangePicker value={range} onChange={(v) => setRange(v as [Dayjs, Dayjs] | null)} />
          <Select allowClear style={{ width: 140 }} placeholder="模块" options={MODULE_OPTIONS} value={module} onChange={setModule} />
          <Select allowClear style={{ width: 120 }} placeholder="结果" options={RESULT_OPTIONS} value={result} onChange={setResult} />
          <Select allowClear style={{ width: 120 }} placeholder="风险" options={RISK_OPTIONS} value={riskLevel} onChange={setRiskLevel} />
          <Input allowClear style={{ width: 320 }} placeholder="搜索操作人/对象/事件/错误信息/TraceId" value={keyword} onChange={(e) => setKeyword(e.target.value)} />
          <Button type="primary" onClick={() => { void loadSummary(); void loadEvents(1, eventSize); void loadLoginEvents(1, loginSize); void loadAlerts(1, alertSize); }}>查询</Button>
          <Button onClick={resetFilters}>重置</Button>
          {activeTab === 'events' ? <Button onClick={exportEvents}>导出 Excel</Button> : null}
          {activeTab === 'login' ? <Button onClick={exportLogins}>导出 Excel</Button> : null}
        </Space>
      </Card>

      <Card>
        <Tabs
          activeKey={activeTab}
          onChange={(key) => setActiveTab(key as 'events' | 'login' | 'risk')}
          items={[
            {
              key: 'events',
              label: '审计事件',
              children: (
                <Space direction="vertical" style={{ width: '100%' }}>
                  <Table
                    rowKey="id"
                    loading={eventLoading}
                    dataSource={events}
                    scroll={{ x: 1300 }}
                    pagination={{ current: eventPage, pageSize: eventSize, total: eventTotal, onChange: (p, s) => void loadEvents(p, s) }}
                    columns={[
                      { title: '时间', dataIndex: 'createdAt', width: 200, render: formatTimeMs },
                      { title: '模块', dataIndex: 'module', width: 120, render: (v: string) => <Tag>{labelOf(MODULE_LABEL, v)}</Tag> },
                      { title: '事件', dataIndex: 'eventType', width: 180, render: (v: string) => labelOf(AUDIT_ACTION_LABEL, v) },
                      { title: '动作', dataIndex: 'action', width: 140, render: (v: string) => labelOf(AUDIT_ACTION_LABEL, v) },
                      { title: '操作人', width: 160, render: (_: unknown, row: AuditEventItem) => row.actorName || row.actorId || '-' },
                      { title: '对象', width: 180, render: (_: unknown, row: AuditEventItem) => targetDisplay(row) },
                      { title: '结果', dataIndex: 'result', width: 100, render: (v: string) => <Tag color={v === 'SUCCESS' ? 'green' : 'red'}>{labelOf(RESULT_LABEL, v)}</Tag> },
                      { title: '风险', dataIndex: 'riskLevel', width: 100, render: (v: string) => labelOf(RISK_LABEL, v) },
                      { title: 'IP', dataIndex: 'ipAddress', width: 150, render: (v?: string) => v || '-' },
                      { title: '浏览器', dataIndex: 'userAgent', width: 220, ellipsis: true, render: (v?: string) => v || '-' },
                      { title: '操作', width: 90, fixed: 'right' as const, render: (_: unknown, row: AuditEventItem) => <Button type="link" onClick={() => void openDetail(row.id)}>详情</Button> },
                    ]}
                  />
                </Space>
              ),
            },
            {
              key: 'login',
              label: '登录事件',
              children: (
                <Space direction="vertical" style={{ width: '100%' }}>
                  <Table
                    rowKey="id"
                    loading={loginLoading}
                    dataSource={loginEvents}
                    scroll={{ x: 1100 }}
                    pagination={{ current: loginPage, pageSize: loginSize, total: loginTotal, onChange: (p, s) => void loadLoginEvents(p, s) }}
                    columns={[
                      { title: '时间', dataIndex: 'createdAt', width: 200, render: formatTimeMs },
                      { title: '用户ID', dataIndex: 'userId', width: 100, render: (v?: number) => v || '-' },
                      { title: '手机号', dataIndex: 'mobile', width: 140, render: (v?: string) => v || '-' },
                      { title: '登录方式', dataIndex: 'loginType', width: 120, render: (v: string) => labelOf(LOGIN_TYPE_LABEL, v) },
                      { title: '结果', dataIndex: 'result', width: 100, render: (v: string) => <Tag color={v === 'SUCCESS' ? 'green' : 'red'}>{labelOf(RESULT_LABEL, v)}</Tag> },
                      { title: '失败原因', dataIndex: 'failureReason', width: 180, render: (v?: string) => v || '-' },
                      { title: 'IP', dataIndex: 'ipAddress', width: 150, render: (v?: string) => v || '-' },
                      { title: '浏览器', dataIndex: 'userAgent', width: 220, ellipsis: true, render: (v?: string) => v || '-' },
                    ]}
                  />
                </Space>
              ),
            },
            {
              key: 'risk',
              label: '风险告警',
              children: (
                <Table
                  rowKey="id"
                  loading={alertLoading}
                  dataSource={alerts}
                  pagination={{ current: alertPage, pageSize: alertSize, total: alertTotal, onChange: (p, s) => void loadAlerts(p, s) }}
                  columns={[
                    { title: '时间', dataIndex: 'createdAt', width: 200, render: formatTimeMs },
                    { title: '规则', dataIndex: 'ruleCode', width: 220, render: (v: string) => labelOf(RISK_RULE_LABEL, v) },
                    { title: '风险等级', dataIndex: 'riskLevel', width: 110, render: (v: string) => <Tag color={v === 'HIGH' || v === 'CRITICAL' ? 'red' : 'orange'}>{labelOf(RISK_LABEL, v)}</Tag> },
                    { title: '关联事件ID', dataIndex: 'auditEventId', width: 130, render: (v?: number) => v || '-' },
                    { title: '状态', dataIndex: 'status', width: 120, render: (v: string) => ALERT_STATUS_LABEL[v] || '未知' },
                    { title: '备注', dataIndex: 'note', render: (v?: string) => v || '-' },
                    {
                      title: '操作',
                      width: 180,
                      render: (_: unknown, row: AuditRiskAlertItem) => (
                        <Space size={4}>
                          <Button
                            type="link"
                            disabled={row.status === 'RESOLVED'}
                            onClick={async () => {
                              await updateAuditRiskAlert(row.id, { status: 'RESOLVED', note: '已处理' });
                              msgApi.success('已标记为已处理');
                              void loadAlerts(alertPage, alertSize);
                            }}
                          >
                            标记已处理
                          </Button>
                          <Button
                            type="link"
                            disabled={row.status === 'IGNORED'}
                            onClick={async () => {
                              await updateAuditRiskAlert(row.id, { status: 'IGNORED', note: '已忽略' });
                              msgApi.success('已标记为忽略');
                              void loadAlerts(alertPage, alertSize);
                            }}
                          >
                            忽略
                          </Button>
                        </Space>
                      ),
                    },
                  ]}
                />
              ),
            },
          ]}
        />
      </Card>

      <Drawer title="审计事件详情" width={820} open={detailOpen} onClose={() => setDetailOpen(false)}>
        {!detail ? (
          <Text type="secondary">暂无详情</Text>
        ) : (
          <Space direction="vertical" size={12} style={{ width: '100%' }} className="audit-detail-drawer">
            <Card size="small" title="基础信息">
              <Descriptions column={{ xs: 1, sm: 2 }} size="small" className="audit-detail-descriptions">
                <Descriptions.Item label="事件ID">{detail.id}</Descriptions.Item>
                <Descriptions.Item label="TraceId">{detail.traceId || '-'}</Descriptions.Item>
                <Descriptions.Item label="模块">{labelOf(MODULE_LABEL, detail.module)}</Descriptions.Item>
                <Descriptions.Item label="事件">{labelOf(AUDIT_ACTION_LABEL, detail.eventType)}</Descriptions.Item>
                <Descriptions.Item label="动作">{labelOf(AUDIT_ACTION_LABEL, detail.action)}</Descriptions.Item>
                <Descriptions.Item label="结果">{labelOf(RESULT_LABEL, detail.result)}</Descriptions.Item>
                <Descriptions.Item label="风险等级">{labelOf(RISK_LABEL, detail.riskLevel)}</Descriptions.Item>
                <Descriptions.Item label="创建时间">{formatTimeMs(detail.createdAt)}</Descriptions.Item>
                <Descriptions.Item label="操作人">{detail.actorName || detail.actorId || '-'}</Descriptions.Item>
                <Descriptions.Item label="操作人角色">{labelOf(ACTOR_ROLE_LABEL, detail.actorRole, detail.actorRole || '-')}</Descriptions.Item>
                <Descriptions.Item label="目标对象" span={2}>{targetDisplay(detail)}</Descriptions.Item>
              </Descriptions>
            </Card>

            <Card size="small" title="请求上下文">
              <Descriptions column={{ xs: 1, sm: 2 }} size="small" className="audit-detail-descriptions">
                <Descriptions.Item label="IP 地址">{detail.ipAddress || '-'}</Descriptions.Item>
                <Descriptions.Item label="请求方法">{detail.requestMethod || '-'}</Descriptions.Item>
                <Descriptions.Item label="请求路径" span={2}>{detail.requestPath || '-'}</Descriptions.Item>
                <Descriptions.Item label="浏览器信息" span={2}>{detail.userAgent || '-'}</Descriptions.Item>
              </Descriptions>
            </Card>

            <Card size="small" title="错误信息">
              <Descriptions column={{ xs: 1, sm: 2 }} size="small" className="audit-detail-descriptions">
                <Descriptions.Item label="错误码">{detail.errorCode || '-'}</Descriptions.Item>
                <Descriptions.Item label="错误信息">{detail.errorMessage || '-'}</Descriptions.Item>
              </Descriptions>
            </Card>

            <Card size="small" title="链路回放 + 差异面板">
              <Row gutter={12}>
                <Col xs={24} md={10}>
                  <div style={{ maxHeight: 460, overflow: 'auto', paddingRight: 8 }}>
                    <Timeline
                      items={(replayNodes || []).map((node) => ({
                        color: node.result === 'SUCCESS' ? 'green' : 'red',
                        children: (
                          <Space direction="vertical" size={2}>
                            <Text strong>{labelOf(AUDIT_ACTION_LABEL, node.action, node.action || '-')}</Text>
                            <Text type="secondary">
                              {node.actorName || node.actorId || '-'} · {labelOf(ACTOR_ROLE_LABEL, node.actorRole, node.actorRole || '-')}
                            </Text>
                            <Text type="secondary">{formatTimeMs(node.createdAt)}</Text>
                          </Space>
                        ),
                      }))}
                    />
                  </div>
                </Col>
                <Col xs={24} md={14}>
                  <Table
                    rowKey={(row, index) => `${row.path}-${row.changeType}-${index || 0}`}
                    size="small"
                    pagination={false}
                    dataSource={diffEntries}
                    scroll={{ y: 430 }}
                    locale={{ emptyText: '当前事件无差异内容' }}
                    columns={[
                      { title: '路径', dataIndex: 'path', width: 180 },
                      { title: '变更', dataIndex: 'changeType', width: 80 },
                      { title: 'Before', dataIndex: 'beforeValue', render: (v?: string) => v || '-' },
                      { title: 'After', dataIndex: 'afterValue', render: (v?: string) => v || '-' },
                    ]}
                  />
                </Col>
              </Row>
            </Card>

            <Card size="small" title="变更内容">
              <Tabs
                items={[
                  { key: 'before', label: 'Before', children: <pre className="audit-json-block">{prettyJson(detail.beforeJson)}</pre> },
                  { key: 'after', label: 'After', children: <pre className="audit-json-block">{prettyJson(detail.afterJson)}</pre> },
                  { key: 'extra', label: 'Extra', children: <pre className="audit-json-block">{prettyJson(detail.extraJson)}</pre> },
                ]}
              />
            </Card>
          </Space>
        )}
      </Drawer>
    </Space>
  );
}
