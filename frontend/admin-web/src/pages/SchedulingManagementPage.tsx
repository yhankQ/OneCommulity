import { Button, Card, DatePicker, Form, Input, InputNumber, Modal, Select, Space, Statistic, Switch, Table, Tabs, Tag, TimePicker, message } from 'antd';
import dayjs, { type Dayjs } from 'dayjs';
import { useEffect, useMemo, useState } from 'react';
import {
  batchAssignSchedule,
  copyWeekSchedule,
  deleteHolidays,
  deleteSchedule,
  getLeaveStatistics,
  getScheduleCalendar,
  getScheduleRule,
  getSchedulingStatistics,
  listAttendance,
  listHolidays,
  listLeaveRequests,
  listSchedulingReminders,
  listShiftDefinitions,
  reviewLeaveRequest,
  saveHoliday,
  saveScheduleRule,
  saveShiftDefinition,
  sendBatchReminders,
  updateSchedule,
  updateAttendanceRecord,
} from '../api/scheduling';
import { listStaff } from '../api/staff';
import type { AdminStaffItem, AttendanceRecordItem, HolidayItem, LeaveRequestItem, ScheduleCalendarItem, ScheduleRuleItem, ShiftDefinitionItem } from '../api/types';
import { readSession } from '../session';
import { exportRowsToExcel } from '../utils/excel';

const { RangePicker } = DatePicker;

const SHIFT_CODE_TEMPLATES = [
  { label: '自动生成（推荐）', value: '' },
  { label: 'EARLY 早班', value: 'EARLY' },
  { label: 'MIDDLE 中班', value: 'MIDDLE' },
  { label: 'NIGHT 晚班', value: 'NIGHT' },
  { label: 'REST 休息', value: 'REST' },
];

const ATTENDANCE_STATUS_OPTIONS = [
  { label: '正常', value: 'NORMAL' },
  { label: '迟到', value: 'LATE' },
  { label: '早退', value: 'EARLY_LEAVE' },
  { label: '缺勤', value: 'ABSENT' },
];

const LEAVE_STATUS_OPTIONS = [
  { label: '全部', value: '' },
  { label: '待审批', value: 'PENDING' },
  { label: '已通过', value: 'APPROVED' },
  { label: '已驳回', value: 'REJECTED' },
];

const LEAVE_TYPE_MAP: Record<string, string> = { PERSONAL: '事假', SICK: '病假', ANNUAL: '年假' };
const REMIND_TYPE_MAP: Record<string, string> = {
  MANUAL_NOTIFY: '通用通知',
  ATTENDANCE_REMINDER: '考勤提醒',
  LEAVE_REVIEW: '请假审批通知',
  SCHEDULE_PUBLISHED: '排班发布通知',
};

function remindTypeText(type?: string) {
  if (!type) return '通用通知';
  return REMIND_TYPE_MAP[type] || '其他通知';
}

type ReminderRow = { id: number; userId: number; remindType: string; title: string; contentText: string; readFlag: boolean; createdAt: string };

function attendanceStatusText(status?: string) {
  const code = String(status || '').toUpperCase();
  return ATTENDANCE_STATUS_OPTIONS.find((x) => x.value === code)?.label || code || '-';
}

function formatDateTime(value?: string) {
  if (!value) return '-';
  const parsed = dayjs(value);
  if (parsed.isValid()) return parsed.format('YYYY-MM-DD HH:mm:ss');
  return String(value).replace('T', ' ').slice(0, 19);
}

type AttendanceStatsPeriod = 'DAY' | 'MONTH' | 'YEAR';
type LeaveStatsPeriod = 'DAY' | 'WEEK' | 'MONTH' | 'YEAR';

function resolveAttendancePeriodRange(period: AttendanceStatsPeriod, anchor: Dayjs): [string, string] {
  const unit = period === 'DAY' ? 'day' : period === 'MONTH' ? 'month' : 'year';
  return [anchor.startOf(unit).format('YYYY-MM-DD'), anchor.endOf(unit).format('YYYY-MM-DD')];
}

export function SchedulingManagementPage() {
  const [msgApi, contextHolder] = message.useMessage();
  const session = readSession();
  const operatorId = session?.userId || 0;

  const [activeTab, setActiveTab] = useState('schedule');
  const [loading, setLoading] = useState(false);
  const [staffRows, setStaffRows] = useState<AdminStaffItem[]>([]);
  const staffNameMap = useMemo(() => Object.fromEntries(staffRows.map((x) => [x.id, x.name])), [staffRows]);
  const staffOptions = useMemo(() => staffRows.map((x) => ({ label: `${x.name} (${x.id})`, value: x.id })), [staffRows]);

  const [dateRange, setDateRange] = useState<[Dayjs, Dayjs] | null>([dayjs().startOf('month'), dayjs().endOf('month')]);
  const [holidayRange, setHolidayRange] = useState<[Dayjs, Dayjs] | null>([dayjs().startOf('month'), dayjs().endOf('month')]);
  const [quickAssignStaffIds, setQuickAssignStaffIds] = useState<number[]>([]);
  const [assignShiftId, setAssignShiftId] = useState<number>();
  const [assignDate, setAssignDate] = useState(dayjs());

  const [shifts, setShifts] = useState<ShiftDefinitionItem[]>([]);
  const [holidays, setHolidays] = useState<HolidayItem[]>([]);
  const [holidayOpen, setHolidayOpen] = useState(false);
  const [holidayEditing, setHolidayEditing] = useState<HolidayItem | null>(null);
  const [selectedHolidayName, setSelectedHolidayName] = useState<string>();
  const [selectedHolidayIds, setSelectedHolidayIds] = useState<number[]>([]);
  const [holidayForm] = Form.useForm();
  const [shiftOpen, setShiftOpen] = useState(false);
  const [shiftForm] = Form.useForm();
  const [scheduleOpen, setScheduleOpen] = useState(false);
  const [scheduleEditing, setScheduleEditing] = useState<ScheduleCalendarItem | null>(null);
  const [scheduleForm] = Form.useForm();
  const [rule, setRule] = useState<ScheduleRuleItem | null>(null);
  const [calendarRows, setCalendarRows] = useState<ScheduleCalendarItem[]>([]);
  const [statistics, setStatistics] = useState({ attendanceRate: 0, totalWorkMinutes: 0, totalOvertimeMinutes: 0, conflicts: [] as Array<Record<string, unknown>> });

  const [attendanceRows, setAttendanceRows] = useState<AttendanceRecordItem[]>([]);
  const [attendanceStaffId, setAttendanceStaffId] = useState<number>();
  const [attendancePeriod, setAttendancePeriod] = useState<AttendanceStatsPeriod>('MONTH');
  const [attendanceAnchor, setAttendanceAnchor] = useState(dayjs());
  const [attendanceForm] = Form.useForm();
  const [attendanceOpen, setAttendanceOpen] = useState(false);
  const [attendanceEditing, setAttendanceEditing] = useState<AttendanceRecordItem | null>(null);

  const [leaveRows, setLeaveRows] = useState<LeaveRequestItem[]>([]);
  const [leaveStatus, setLeaveStatus] = useState('');
  const [leaveStaffId, setLeaveStaffId] = useState<number>();
  const [leaveRange, setLeaveRange] = useState<[Dayjs, Dayjs] | null>([dayjs().startOf('month'), dayjs().endOf('month')]);
  const [leaveStatsPeriod, setLeaveStatsPeriod] = useState<LeaveStatsPeriod>('MONTH');
  const [leaveStatsAnchor, setLeaveStatsAnchor] = useState(dayjs());
  const [leaveStats, setLeaveStats] = useState<{
    period: LeaveStatsPeriod;
    from: string;
    to: string;
    totalLeaveCount: number;
    staffLeaveCount: Array<{ staffId: number; leaveCount: number }>;
  }>({
    period: 'MONTH',
    from: '',
    to: '',
    totalLeaveCount: 0,
    staffLeaveCount: [],
  });

  const [notifyForm] = Form.useForm();
  const [notifyUserIds, setNotifyUserIds] = useState<number[]>([]);
  const [reminderRows, setReminderRows] = useState<ReminderRow[]>([]);

  const loadStaff = async () => {
    const page = await listStaff({ page: 0, size: 500, status: 'ENABLED' });
    setStaffRows(page.content || []);
  };

  const loadSchedule = async () => {
    const from = dateRange?.[0]?.format('YYYY-MM-DD');
    const to = dateRange?.[1]?.format('YYYY-MM-DD');
    const [shiftData, ruleData, calendarData, statsData] = await Promise.all([
      listShiftDefinitions(),
      getScheduleRule(),
      getScheduleCalendar({ from, to }),
      getSchedulingStatistics({ from, to }),
    ]);
    setShifts(shiftData);
    setRule(ruleData);
    setCalendarRows(calendarData);
    setStatistics({
      attendanceRate: Number(statsData.attendanceRate || 0),
      totalWorkMinutes: Number(statsData.totalWorkMinutes || 0),
      totalOvertimeMinutes: Number(statsData.totalOvertimeMinutes || 0),
      conflicts: Array.isArray(statsData.conflicts) ? statsData.conflicts : [],
    });
  };

  const loadAttendance = async () => {
    const [from, to] = resolveAttendancePeriodRange(attendancePeriod, attendanceAnchor);
    const rows = await listAttendance({ from, to, staffId: attendanceStaffId });
    setAttendanceRows(rows || []);
  };

  const loadLeaves = async () => {
    const from = leaveRange?.[0]?.format('YYYY-MM-DD');
    const to = leaveRange?.[1]?.format('YYYY-MM-DD');
    const page = await listLeaveRequests({ status: leaveStatus || undefined, staffId: leaveStaffId, from, to, page: 0, size: 100 });
    setLeaveRows(page.content || []);
  };

  const loadLeaveStatistics = async () => {
    const data = await getLeaveStatistics({
      period: leaveStatsPeriod,
      anchor: leaveStatsAnchor.format('YYYY-MM-DD'),
      status: leaveStatus || undefined,
    });
    setLeaveStats({
      period: data.period || leaveStatsPeriod,
      from: data.from || '',
      to: data.to || '',
      totalLeaveCount: Number(data.totalLeaveCount || 0),
      staffLeaveCount: Array.isArray(data.staffLeaveCount) ? data.staffLeaveCount : [],
    });
  };

  const loadHolidays = async () => {
    const from = holidayRange?.[0]?.format('YYYY-MM-DD');
    const to = holidayRange?.[1]?.format('YYYY-MM-DD');
    const rows = await listHolidays({ from, to });
    setHolidays(rows || []);
  };

  const loadLeavePanel = async () => {
    await Promise.all([loadLeaves(), loadLeaveStatistics()]);
  };

  const loadReminders = async () => {
    const page = await listSchedulingReminders({ page: 0, size: 100 });
    setReminderRows((page.content || []) as ReminderRow[]);
  };

  const loadAll = async () => {
    setLoading(true);
    try {
      await Promise.all([loadStaff(), loadSchedule(), loadHolidays(), loadAttendance(), loadLeavePanel(), loadReminders()]);
    } catch (e) {
      msgApi.error((e as Error).message || '加载失败');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadAll();
  }, []);

  useEffect(() => {
    if (!selectedHolidayIds.length) return;
    const idSet = new Set(holidays.map((item) => item.id));
    setSelectedHolidayIds((prev) => prev.filter((id) => idSet.has(id)));
  }, [holidays, selectedHolidayIds.length]);

  const scheduleColumns = [
    { title: '日期', dataIndex: 'scheduleDate', width: 120 },
    { title: '员工', dataIndex: 'staffName', width: 170, render: (v: string, row: ScheduleCalendarItem) => `${v || '-'}(${row.staffId})` },
    { title: '班次', dataIndex: 'shiftName', width: 120 },
    { title: '状态', dataIndex: 'status', width: 100, render: (v: string) => (v === 'PUBLISHED' ? <Tag color="processing">已发布</Tag> : <Tag>{v || '-'}</Tag>) },
    { title: '加班(分钟)', dataIndex: 'overtimeMinutes', width: 120 },
    { title: '备注', dataIndex: 'noteText', render: (v: string) => v || '-' },
    {
      title: '操作',
      width: 160,
      render: (_: unknown, row: ScheduleCalendarItem) => (
        <Space size={4}>
          <Button
            size="small"
            onClick={() => {
              setScheduleEditing(row);
              scheduleForm.setFieldsValue({
                staffId: row.staffId,
                scheduleDate: dayjs(row.scheduleDate),
                shiftId: row.shiftId,
                noteText: row.noteText || '',
              });
              setScheduleOpen(true);
            }}
          >
            编辑
          </Button>
          <Button
            size="small"
            danger
            onClick={() =>
              Modal.confirm({
                title: '确认删除该排班吗？',
                onOk: async () => {
                  await deleteSchedule(row.id, operatorId);
                  msgApi.success('排班已删除');
                  await loadSchedule();
                },
              })
            }
          >
            删除
          </Button>
        </Space>
      ),
    },
  ];

  const holidayColumns = [
    { title: '日期', dataIndex: 'holidayDate', width: 130 },
    { title: '名称', dataIndex: 'holidayName', width: 150 },
    { title: '类型', dataIndex: 'holidayType', width: 120, render: (v: string) => (v === 'STATUTORY' ? '法定节假日' : v === 'SHIFTED' ? '调休日' : v) },
    { title: '启用', dataIndex: 'enabled', width: 80, render: (v: boolean) => (v ? '是' : '否') },
    {
      title: '操作',
      width: 90,
      render: (_: unknown, row: HolidayItem) => (
        <Button
          size="small"
          onClick={() => {
            setHolidayEditing(row);
            holidayForm.setFieldsValue({
              holidayRange: [dayjs(row.holidayDate), dayjs(row.holidayDate)],
              holidayName: row.holidayName,
              holidayType: row.holidayType,
              enabled: row.enabled,
            });
            setHolidayOpen(true);
          }}
        >
          编辑
        </Button>
      ),
    },
  ];

  const holidayNameOptions = useMemo(
    () =>
      Array.from(new Set(holidays.map((item) => String(item.holidayName || '').trim()).filter(Boolean)))
        .sort((a, b) => a.localeCompare(b, 'zh-CN'))
        .map((name) => ({ label: name, value: name })),
    [holidays],
  );

  const filteredHolidays = useMemo(
    () => holidays.filter((item) => !selectedHolidayName || String(item.holidayName || '') === selectedHolidayName),
    [holidays, selectedHolidayName],
  );

  const attendanceColumns = [
    { title: '员工', dataIndex: 'staffId', width: 170, render: (v: number) => staffNameMap[v] || `员工${v}` },
    { title: '日期', dataIndex: 'attendanceDate', width: 120 },
    { title: '签到', dataIndex: 'checkInAt', width: 170, render: (v?: string) => v || '-' },
    { title: '签退', dataIndex: 'checkOutAt', width: 170, render: (v?: string) => v || '-' },
    { title: '工时(分钟)', dataIndex: 'workMinutes', width: 110 },
    { title: '状态', dataIndex: 'status', width: 100, render: (v: string) => <Tag>{attendanceStatusText(v)}</Tag> },
    {
      title: '修正',
      width: 90,
      render: (_: unknown, row: AttendanceRecordItem) => (
        <Button size="small" onClick={() => { setAttendanceEditing(row); attendanceForm.setFieldsValue({ status: row.status || 'NORMAL', abnormalReason: row.abnormalReason, overtimeMinutes: row.overtimeMinutes || 0 }); setAttendanceOpen(true); }}>
          修正
        </Button>
      ),
    },
  ];

  const attendanceStats = useMemo(() => {
    const normalIds = new Set<number>();
    const lateIds = new Set<number>();
    const earlyLeaveIds = new Set<number>();
    const offDutyIds = new Set<number>();
    const absentIds = new Set<number>();

    for (const row of attendanceRows) {
      const staffId = Number(row.staffId);
      if (!staffId) continue;
      const status = String(row.status || '').toUpperCase();
      if (status === 'NORMAL') normalIds.add(staffId);
      if (status === 'LATE') lateIds.add(staffId);
      if (status === 'EARLY_LEAVE') earlyLeaveIds.add(staffId);
      if (status === 'ABSENT') absentIds.add(staffId);
      if (row.checkOutAt) offDutyIds.add(staffId);
    }

    const mapNames = (ids: Set<number>) => Array.from(ids).map((id) => staffNameMap[id] || `员工${id}`);

    return {
      normal: { count: normalIds.size, names: mapNames(normalIds) },
      late: { count: lateIds.size, names: mapNames(lateIds) },
      offDuty: { count: offDutyIds.size, names: mapNames(offDutyIds) },
      earlyLeave: { count: earlyLeaveIds.size, names: mapNames(earlyLeaveIds) },
      absent: { count: absentIds.size, names: mapNames(absentIds) },
    };
  }, [attendanceRows, staffNameMap]);

  const attendanceSummaryRows = useMemo(
    () => [
      { key: 'normal', label: '正常打卡', count: attendanceStats.normal.count, names: attendanceStats.normal.names.join('、') || '无' },
      { key: 'late', label: '迟到', count: attendanceStats.late.count, names: attendanceStats.late.names.join('、') || '无' },
      { key: 'offDuty', label: '已下班', count: attendanceStats.offDuty.count, names: attendanceStats.offDuty.names.join('、') || '无' },
      { key: 'earlyLeave', label: '早退', count: attendanceStats.earlyLeave.count, names: attendanceStats.earlyLeave.names.join('、') || '无' },
      { key: 'absent', label: '缺勤', count: attendanceStats.absent.count, names: attendanceStats.absent.names.join('、') || '无' },
    ],
    [attendanceStats],
  );

  const leaveColumns = [
    { title: '申请ID', dataIndex: 'id', width: 90 },
    { title: '员工', dataIndex: 'staffId', width: 170, render: (v: number) => staffNameMap[v] || `员工${v}` },
    { title: '类型', dataIndex: 'leaveType', width: 100, render: (v: string) => LEAVE_TYPE_MAP[v] || v || '-' },
    { title: '开始时间', dataIndex: 'startAt', width: 170, render: (v?: string) => formatDateTime(v) },
    { title: '结束时间', dataIndex: 'endAt', width: 170, render: (v?: string) => formatDateTime(v) },
    { title: '原因', dataIndex: 'reasonText', render: (v?: string) => v || '-' },
    { title: '状态', dataIndex: 'status', width: 100, render: (v: string) => (v === 'PENDING' ? <Tag color="gold">待审批</Tag> : v === 'APPROVED' ? <Tag color="green">已通过</Tag> : <Tag color="red">已驳回</Tag>) },
    {
      title: '审批',
      width: 150,
      render: (_: unknown, row: LeaveRequestItem) => (
        <Space size={4}>
          <Button size="small" disabled={row.status !== 'PENDING'} onClick={async () => { await reviewLeaveRequest(row.id, { status: 'APPROVED', reviewerId: operatorId }); msgApi.success('已通过'); await loadLeavePanel(); }}>
            通过
          </Button>
          <Button size="small" danger disabled={row.status !== 'PENDING'} onClick={async () => { await reviewLeaveRequest(row.id, { status: 'REJECTED', reviewerId: operatorId, note: '审批驳回' }); msgApi.success('已驳回'); await loadLeavePanel(); }}>
            驳回
          </Button>
        </Space>
      ),
    },
  ];

  const leaveStatsColumns = [
    { title: '排名', width: 80, render: (_: unknown, __: { staffId: number; leaveCount: number }, index: number) => index + 1 },
    { title: '员工', dataIndex: 'staffId', width: 220, render: (v: number) => `${staffNameMap[v] || `员工${v}`} (${v})` },
    { title: '请假次数', dataIndex: 'leaveCount', width: 120, sorter: (a: { leaveCount: number }, b: { leaveCount: number }) => a.leaveCount - b.leaveCount },
  ];

  const leaveTopStaff = useMemo(() => leaveStats.staffLeaveCount.slice(0, 5), [leaveStats.staffLeaveCount]);

  const reminderColumns = [
    { title: '通知ID', dataIndex: 'id', width: 90 },
    { title: '接收人', dataIndex: 'userId', width: 170, render: (v: number) => staffNameMap[v] || `员工${v}` },
    { title: '类型', dataIndex: 'remindType', width: 130, render: (v: string) => remindTypeText(v) },
    { title: '标题', dataIndex: 'title', width: 180 },
    { title: '内容', dataIndex: 'contentText' },
  ];

  return (
    <div className="page-stack scheduling-page">
      {contextHolder}

      <Card variant="borderless">
        <Space size={18} wrap>
          <Statistic title="出勤率" value={`${(statistics.attendanceRate * 100).toFixed(1)}%`} />
          <Statistic title="总工时(小时)" value={(statistics.totalWorkMinutes / 60).toFixed(1)} />
          <Statistic title="总加班(小时)" value={(statistics.totalOvertimeMinutes / 60).toFixed(1)} />
          <Statistic title="排班冲突数" value={statistics.conflicts.length} />
        </Space>
      </Card>

      <Tabs
        activeKey={activeTab}
        onChange={setActiveTab}
        items={[
          {
            key: 'schedule',
            label: '排班日历',
            children: (
              <div className="page-stack">
                <Card variant="borderless" className="staff-filter-card">
                  <Space wrap>
                    <RangePicker format="YYYY-MM-DD" value={dateRange} onChange={(v) => setDateRange((v as [Dayjs, Dayjs]) || null)} />
                    <Button type="primary" onClick={() => void loadSchedule()}>查询</Button>
                    <Button onClick={() => setShiftOpen(true)}>新增班次</Button>
                  </Space>
                </Card>
                <Card variant="borderless" title="快速排班（支持复制上周）">
                  <Space wrap>
                    <DatePicker format="YYYY-MM-DD" value={assignDate} onChange={(v) => setAssignDate(v || dayjs())} />
                    <Select placeholder="选择班次" style={{ width: 220 }} value={assignShiftId} onChange={setAssignShiftId} options={shifts.map((x) => ({ label: `${x.shiftName}(${x.shiftCode})`, value: x.id }))} />
                    <Select
                      mode="multiple"
                      allowClear
                      showSearch
                      style={{ width: 340 }}
                      placeholder="选择员工名称（可多选）"
                      options={staffOptions}
                      value={quickAssignStaffIds}
                      onChange={(v) => setQuickAssignStaffIds(v)}
                    />
                    <Button type="primary" onClick={async () => { if (!assignShiftId || !quickAssignStaffIds.length) { msgApi.warning('请选择班次并选择员工名称'); return; } await batchAssignSchedule({ staffIds: quickAssignStaffIds, scheduleDate: assignDate.format('YYYY-MM-DD'), shiftId: assignShiftId, operatorId }); msgApi.success('批量排班成功'); await loadSchedule(); }}>批量排班</Button>
                    <Button onClick={async () => { const toWeekStart = assignDate.startOf('week').add(1, 'day'); await copyWeekSchedule({ fromWeekStart: toWeekStart.subtract(7, 'day').format('YYYY-MM-DD'), toWeekStart: toWeekStart.format('YYYY-MM-DD'), operatorId }); msgApi.success('已复制上周排班'); await loadSchedule(); }}>复制上周排班</Button>
                  </Space>
                </Card>
                <Card variant="borderless" title="排班列表">
                  <Table rowKey="id" loading={loading} columns={scheduleColumns} dataSource={calendarRows} pagination={{ pageSize: 20 }} />
                </Card>
                <Card variant="borderless" title="排班规则">
                  {rule ? (
                    <Space wrap>
                      <InputNumber addonBefore="每周工时上限(分钟)" value={rule.maxWeeklyMinutes} min={60} onChange={(v) => setRule({ ...rule, maxWeeklyMinutes: Number(v || rule.maxWeeklyMinutes) })} />
                      <InputNumber addonBefore="连续上班天数" value={rule.maxConsecutiveWorkDays} min={1} onChange={(v) => setRule({ ...rule, maxConsecutiveWorkDays: Number(v || rule.maxConsecutiveWorkDays) })} />
                      <InputNumber addonBefore="最小轮班间隔(分钟)" value={rule.minShiftIntervalMinutes} min={0} onChange={(v) => setRule({ ...rule, minShiftIntervalMinutes: Number(v || rule.minShiftIntervalMinutes) })} />
                      <Switch checked={rule.allowHolidayAutoSkip} checkedChildren="节假日自动跳过" unCheckedChildren="节假日可排班" onChange={(checked) => setRule({ ...rule, allowHolidayAutoSkip: checked })} />
                      <Button type="primary" onClick={async () => { await saveScheduleRule(rule); msgApi.success('规则已保存'); }}>保存规则</Button>
                    </Space>
                  ) : null}
                </Card>
              </div>
            ),
          },
          {
            key: 'attendance',
            label: '考勤管理',
            children: (
              <div className="page-stack">
                <Card variant="borderless" className="staff-filter-card">
                  <Space wrap>
                    <Select
                      style={{ width: 120 }}
                      value={attendancePeriod}
                      options={[
                        { label: '按日', value: 'DAY' },
                        { label: '按月', value: 'MONTH' },
                        { label: '按年', value: 'YEAR' },
                      ]}
                      onChange={(v) => setAttendancePeriod(v as AttendanceStatsPeriod)}
                    />
                    <DatePicker
                      picker={attendancePeriod === 'DAY' ? 'date' : attendancePeriod === 'MONTH' ? 'month' : 'year'}
                      format={attendancePeriod === 'DAY' ? 'YYYY-MM-DD' : attendancePeriod === 'MONTH' ? 'YYYY-MM' : 'YYYY'}
                      value={attendanceAnchor}
                      onChange={(v) => v && setAttendanceAnchor(v)}
                    />
                    <Select allowClear showSearch placeholder="选择员工" style={{ width: 220 }} options={staffOptions} value={attendanceStaffId} onChange={(v) => setAttendanceStaffId(v)} />
                    <Button type="primary" onClick={() => void loadAttendance()}>查询</Button>
                    <Button
                      onClick={() => {
                        if (!attendanceRows.length) {
                          msgApi.warning('暂无可导出的考勤数据');
                          return;
                        }
                        const [from, to] = resolveAttendancePeriodRange(attendancePeriod, attendanceAnchor);
                        exportRowsToExcel(
                          `attendance_${from}_${to}`,
                          ['员工ID', '员工姓名', '考勤日期', '签到时间', '签退时间', '签到地点', '签退地点', '状态', '异常原因', '工时(分钟)', '加班(分钟)'],
                          attendanceRows.map((row) => [
                            row.staffId,
                            staffNameMap[row.staffId] || `员工${row.staffId}`,
                            row.attendanceDate || '',
                            row.checkInAt || '',
                            row.checkOutAt || '',
                            row.checkInLocation || '',
                            row.checkOutLocation || '',
                            attendanceStatusText(row.status),
                            row.abnormalReason || '',
                            row.workMinutes || 0,
                            row.overtimeMinutes || 0,
                          ]),
                        );
                      }}
                    >
                      导出Excel
                    </Button>
                  </Space>
                </Card>
                <Card variant="borderless" title="考勤统计">
                  <div style={{ display: 'grid', gap: 12, gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))' }}>
                    <Card size="small">
                      <Statistic title="正常打卡人数" value={attendanceStats.normal.count} />
                    </Card>
                    <Card size="small">
                      <Statistic title="迟到人数" value={attendanceStats.late.count} />
                    </Card>
                    <Card size="small">
                      <Statistic title="已下班人数" value={attendanceStats.offDuty.count} />
                    </Card>
                    <Card size="small">
                      <Statistic title="早退人数" value={attendanceStats.earlyLeave.count} />
                    </Card>
                    <Card size="small">
                      <Statistic title="缺勤人数" value={attendanceStats.absent.count} />
                    </Card>
                  </div>
                  <Table
                    style={{ marginTop: 12 }}
                    size="small"
                    rowKey="key"
                    pagination={false}
                    dataSource={attendanceSummaryRows}
                    columns={[
                      { title: '分类', dataIndex: 'label', width: 120 },
                      { title: '人数', dataIndex: 'count', width: 90 },
                      { title: '员工名单', dataIndex: 'names' },
                    ]}
                  />
                </Card>
                <Card variant="borderless" title="考勤列表">
                  <Table rowKey="id" columns={attendanceColumns} dataSource={attendanceRows} pagination={{ pageSize: 20 }} />
                </Card>
              </div>
            ),
          },
          {
            key: 'holiday',
            label: '节假日配置',
            children: (
              <div className="page-stack">
                <Card variant="borderless" className="staff-filter-card">
                  <Space wrap>
                    <RangePicker format="YYYY-MM-DD" value={holidayRange} onChange={(v) => setHolidayRange((v as [Dayjs, Dayjs]) || null)} />
                    <Select
                      allowClear
                      placeholder="选择已有节假日名称"
                      value={selectedHolidayName}
                      onChange={(v) => setSelectedHolidayName(v)}
                      options={holidayNameOptions}
                      style={{ width: 220 }}
                    />
                    <Button type="primary" onClick={() => void loadHolidays()}>查询</Button>
                    <Button onClick={() => { setHolidayEditing(null); holidayForm.resetFields(); setHolidayOpen(true); }}>新增节假日</Button>
                    <Button
                      danger
                      disabled={!selectedHolidayIds.length}
                      onClick={() =>
                        Modal.confirm({
                          title: `确认删除选中的 ${selectedHolidayIds.length} 条节假日吗？`,
                          onOk: async () => {
                            await deleteHolidays(selectedHolidayIds);
                            setSelectedHolidayIds([]);
                            msgApi.success('节假日已删除');
                            await Promise.all([loadHolidays(), loadSchedule()]);
                          },
                        })
                      }
                    >
                      批量删除
                    </Button>
                  </Space>
                </Card>
                <Card variant="borderless" title="节假日列表">
                  <Table
                    rowKey="id"
                    rowSelection={{
                      selectedRowKeys: selectedHolidayIds,
                      onChange: (keys) => setSelectedHolidayIds(keys as number[]),
                    }}
                    dataSource={filteredHolidays}
                    columns={holidayColumns}
                    pagination={{ pageSize: 20 }}
                  />
                </Card>
              </div>
            ),
          },
          {
            key: 'leave',
            label: '请假审批',
            children: (
              <div className="page-stack">
                <Card variant="borderless" className="staff-filter-card">
                  <Space wrap>
                    <RangePicker format="YYYY-MM-DD" value={leaveRange} onChange={(v) => setLeaveRange((v as [Dayjs, Dayjs]) || null)} />
                    <Select allowClear showSearch placeholder="选择员工" style={{ width: 220 }} options={staffOptions} value={leaveStaffId} onChange={(v) => setLeaveStaffId(v)} />
                    <Select value={leaveStatus} onChange={setLeaveStatus} options={LEAVE_STATUS_OPTIONS} style={{ width: 140 }} />
                    <Button type="primary" onClick={() => void loadLeavePanel()}>查询</Button>
                    <Select
                      style={{ width: 140 }}
                      value={leaveStatsPeriod}
                      options={[
                        { label: '按日', value: 'DAY' },
                        { label: '按周', value: 'WEEK' },
                        { label: '按月', value: 'MONTH' },
                        { label: '按年', value: 'YEAR' },
                      ]}
                      onChange={(v) => setLeaveStatsPeriod(v as LeaveStatsPeriod)}
                    />
                    <DatePicker
                      picker={leaveStatsPeriod === 'MONTH' ? 'month' : leaveStatsPeriod === 'YEAR' ? 'year' : 'date'}
                      format={leaveStatsPeriod === 'MONTH' ? 'YYYY-MM' : leaveStatsPeriod === 'YEAR' ? 'YYYY' : 'YYYY-MM-DD'}
                      value={leaveStatsAnchor}
                      onChange={(v) => v && setLeaveStatsAnchor(v)}
                    />
                    <Button onClick={() => void loadLeaveStatistics()}>刷新统计</Button>
                  </Space>
                </Card>
                <Card variant="borderless" title="请假统计（员工请假次数）">
                  <div style={{ display: 'grid', gap: 12, gridTemplateColumns: 'repeat(auto-fit, minmax(280px, 1fr))' }}>
                    <Card size="small">
                      <Space size={20} wrap>
                        <Statistic title="请假总次数" value={leaveStats.totalLeaveCount} />
                        <Statistic title="涉及员工数" value={leaveStats.staffLeaveCount.length} />
                      </Space>
                      <div style={{ marginTop: 8 }}>统计区间：{`${leaveStats.from || '-'} ~ ${leaveStats.to || '-'}`}</div>
                    </Card>
                    <Card size="small" title="高频请假员工 TOP5">
                      <Space direction="vertical" size={6} style={{ width: '100%' }}>
                        {leaveTopStaff.length
                          ? leaveTopStaff.map((item, index) => (
                              <div key={item.staffId}>
                                {index + 1}. {staffNameMap[item.staffId] || `员工${item.staffId}`}（{item.leaveCount}次）
                              </div>
                            ))
                          : <div>无</div>}
                      </Space>
                    </Card>
                  </div>
                  <Table
                    style={{ marginTop: 12 }}
                    rowKey="staffId"
                    columns={leaveStatsColumns}
                    dataSource={leaveStats.staffLeaveCount}
                    pagination={{ pageSize: 10 }}
                  />
                </Card>
                <Card variant="borderless" title="请假申请列表">
                  <Table rowKey="id" columns={leaveColumns} dataSource={leaveRows} pagination={{ pageSize: 20 }} />
                </Card>
              </div>
            ),
          },
          {
            key: 'notify',
            label: '通知中心',
            children: (
              <div className="page-stack">
                <Card variant="borderless" title="发送通知">
                  <Form form={notifyForm} layout="vertical" onFinish={async (values) => { if (!notifyUserIds.length) { msgApi.warning('请选择接收人'); return; } await sendBatchReminders({ userIds: notifyUserIds, remindType: values.remindType, title: values.title, contentText: values.contentText, refType: 'MANUAL' }); msgApi.success('通知发送成功'); setNotifyUserIds([]); notifyForm.resetFields(); await loadReminders(); }}>
                    <Form.Item label="接收人（物业员工）" required>
                      <Select mode="multiple" allowClear showSearch placeholder="请选择物业员工" options={staffOptions} value={notifyUserIds} onChange={(v) => setNotifyUserIds(v)} />
                    </Form.Item>
                    <Form.Item name="remindType" label="通知类型" initialValue="MANUAL_NOTIFY">
                      <Select options={[{ label: '通用通知', value: 'MANUAL_NOTIFY' }, { label: '考勤提醒', value: 'ATTENDANCE_REMINDER' }, { label: '请假审批通知', value: 'LEAVE_REVIEW' }]} />
                    </Form.Item>
                    <Form.Item name="title" label="标题" rules={[{ required: true, message: '请输入标题' }]}><Input maxLength={64} /></Form.Item>
                    <Form.Item name="contentText" label="内容" rules={[{ required: true, message: '请输入通知内容' }]}><Input.TextArea rows={3} maxLength={300} /></Form.Item>
                    <Button type="primary" htmlType="submit">发送通知</Button>
                  </Form>
                </Card>
                <Card variant="borderless" title="通知记录">
                  <Button style={{ marginBottom: 12 }} onClick={() => void loadReminders()}>刷新</Button>
                  <Table rowKey="id" columns={reminderColumns} dataSource={reminderRows} pagination={{ pageSize: 20 }} />
                </Card>
              </div>
            ),
          },
        ]}
      />

      <Modal open={attendanceOpen} title="修正考勤" onCancel={() => setAttendanceOpen(false)} onOk={() => attendanceForm.submit()} destroyOnClose>
        <Form form={attendanceForm} layout="vertical" onFinish={async (values) => { if (!attendanceEditing) return; await updateAttendanceRecord(attendanceEditing.id, { status: values.status, abnormalReason: values.abnormalReason, overtimeMinutes: values.overtimeMinutes }, operatorId); msgApi.success('考勤已修正'); setAttendanceOpen(false); await loadAttendance(); }}>
          <Form.Item name="status" label="状态"><Select options={ATTENDANCE_STATUS_OPTIONS} /></Form.Item>
          <Form.Item name="abnormalReason" label="异常原因"><Input /></Form.Item>
          <Form.Item name="overtimeMinutes" label="加班分钟"><InputNumber min={0} style={{ width: '100%' }} /></Form.Item>
        </Form>
      </Modal>

      <Modal
        open={scheduleOpen}
        title="编辑排班"
        onCancel={() => { setScheduleOpen(false); setScheduleEditing(null); scheduleForm.resetFields(); }}
        onOk={() => scheduleForm.submit()}
        destroyOnClose
      >
        <Form
          form={scheduleForm}
          layout="vertical"
          onFinish={async (values) => {
            if (!scheduleEditing) return;
            await updateSchedule(scheduleEditing.id, {
              staffId: Number(values.staffId),
              scheduleDate: dayjs(values.scheduleDate).format('YYYY-MM-DD'),
              shiftId: Number(values.shiftId),
              operatorId,
              noteText: values.noteText || undefined,
            });
            msgApi.success('排班已更新');
            setScheduleOpen(false);
            setScheduleEditing(null);
            scheduleForm.resetFields();
            await loadSchedule();
          }}
        >
          <Form.Item name="staffId" label="员工" rules={[{ required: true, message: '请选择员工' }]}>
            <Select showSearch options={staffOptions} placeholder="选择员工" />
          </Form.Item>
          <Form.Item name="scheduleDate" label="日期" rules={[{ required: true, message: '请选择日期' }]}>
            <DatePicker format="YYYY-MM-DD" style={{ width: '100%' }} />
          </Form.Item>
          <Form.Item name="shiftId" label="班次" rules={[{ required: true, message: '请选择班次' }]}>
            <Select
              showSearch
              options={shifts.map((x) => ({ label: `${x.shiftName} (${x.shiftCode})`, value: x.id }))}
              placeholder="选择班次"
            />
          </Form.Item>
          <Form.Item name="noteText" label="备注"><Input.TextArea rows={3} maxLength={120} /></Form.Item>
        </Form>
      </Modal>

      <Modal open={shiftOpen} title="新增班次" onCancel={() => setShiftOpen(false)} onOk={() => shiftForm.submit()} destroyOnClose>
        <Form form={shiftForm} layout="vertical" onFinish={async (values) => { await saveShiftDefinition({ shiftCode: values.shiftCode || undefined, shiftName: values.shiftName, startTime: values.startTime ? values.startTime.format('HH:mm:ss') : undefined, endTime: values.endTime ? values.endTime.format('HH:mm:ss') : undefined, restDay: !!values.restDay, enabled: values.enabled !== false, sortNo: values.sortNo || 0 }); msgApi.success('班次保存成功'); setShiftOpen(false); shiftForm.resetFields(); await loadSchedule(); }}>
          <Form.Item name="shiftCode" label="班次编码（可选）"><Select showSearch placeholder="不填则自动生成" options={SHIFT_CODE_TEMPLATES} /></Form.Item>
          <Form.Item name="shiftName" label="班次名称" rules={[{ required: true, message: '请输入班次名称' }]}><Input /></Form.Item>
          <Form.Item name="startTime" label="开始时间"><TimePicker format="HH:mm:ss" style={{ width: '100%' }} /></Form.Item>
          <Form.Item name="endTime" label="结束时间"><TimePicker format="HH:mm:ss" style={{ width: '100%' }} /></Form.Item>
          <Form.Item name="sortNo" label="排序" initialValue={0}><InputNumber min={0} style={{ width: '100%' }} /></Form.Item>
          <Form.Item name="restDay" label="休息日" valuePropName="checked"><Switch /></Form.Item>
          <Form.Item name="enabled" label="启用" valuePropName="checked" initialValue><Switch /></Form.Item>
        </Form>
      </Modal>

      <Modal open={holidayOpen} title={holidayEditing ? '编辑节假日' : '新增节假日'} onCancel={() => { setHolidayOpen(false); setHolidayEditing(null); }} onOk={() => holidayForm.submit()} destroyOnClose>
        <Form form={holidayForm} layout="vertical" onFinish={async (values) => { const range = values.holidayRange as [Dayjs, Dayjs] | undefined; if (!range || range.length !== 2) { msgApi.warning('请选择时间范围'); return; } const start = range[0].startOf('day'); const end = range[1].startOf('day'); const payload = { holidayName: values.holidayName, holidayType: values.holidayType || 'STATUTORY', enabled: values.enabled !== false }; if (holidayEditing) { await saveHoliday({ holidayDate: start.format('YYYY-MM-DD'), ...payload }); } else { for (let cursor = start; cursor.isBefore(end) || cursor.isSame(end, 'day'); cursor = cursor.add(1, 'day')) { await saveHoliday({ holidayDate: cursor.format('YYYY-MM-DD'), ...payload }); } } msgApi.success(holidayEditing ? '节假日已更新' : '节假日已新增'); setHolidayOpen(false); setHolidayEditing(null); holidayForm.resetFields(); await Promise.all([loadSchedule(), loadHolidays()]); }}>
          <Form.Item name="holidayRange" label="时间范围" rules={[{ required: true, message: '请选择时间范围' }]}><RangePicker format="YYYY-MM-DD" style={{ width: '100%' }} /></Form.Item>
          <Form.Item name="holidayName" label="名称" rules={[{ required: true, message: '请输入名称' }]}><Input /></Form.Item>
          <Form.Item name="holidayType" label="类型" initialValue="STATUTORY"><Select options={[{ label: '法定节假日', value: 'STATUTORY' }, { label: '调休日', value: 'SHIFTED' }]} /></Form.Item>
          <Form.Item name="enabled" label="启用" valuePropName="checked" initialValue><Switch /></Form.Item>
        </Form>
      </Modal>
    </div>
  );
}
