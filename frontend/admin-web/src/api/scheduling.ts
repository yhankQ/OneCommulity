import { request } from './http';
import type {
  AttendanceRecordItem,
  HolidayItem,
  LeaveRequestItem,
  PagedResponse,
  ScheduleCalendarItem,
  ScheduleRuleItem,
  ShiftDefinitionItem,
  ShiftSwapRequestItem,
  ShiftTemplateItem,
} from './types';

export function listShiftDefinitions(): Promise<ShiftDefinitionItem[]> {
  return request('/admin/scheduling/shifts');
}

export function saveShiftDefinition(payload: {
  shiftCode: string;
  shiftName: string;
  startTime?: string;
  endTime?: string;
  restDay?: boolean;
  enabled?: boolean;
  sortNo?: number;
}): Promise<ShiftDefinitionItem> {
  return request('/admin/scheduling/shifts', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function updateShiftDefinition(id: number, payload: {
  shiftCode?: string;
  shiftName: string;
  startTime?: string;
  endTime?: string;
  restDay?: boolean;
  enabled?: boolean;
  sortNo?: number;
}): Promise<ShiftDefinitionItem> {
  return request(`/admin/scheduling/shifts/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function deleteShiftDefinition(id: number) {
  return request(`/admin/scheduling/shifts/${id}`, {
    method: 'DELETE',
  });
}

export function listShiftTemplates(): Promise<ShiftTemplateItem[]> {
  return request('/admin/scheduling/templates');
}

export function saveShiftTemplate(payload: {
  id?: number;
  templateName: string;
  descriptionText?: string;
  contentJson?: string;
  enabled?: boolean;
}): Promise<ShiftTemplateItem> {
  return request('/admin/scheduling/templates', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function getScheduleRule(): Promise<ScheduleRuleItem> {
  return request('/admin/scheduling/rules');
}

export function saveScheduleRule(payload: Partial<ScheduleRuleItem>): Promise<ScheduleRuleItem> {
  return request('/admin/scheduling/rules', {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function listHolidays(params?: { from?: string; to?: string }): Promise<HolidayItem[]> {
  const query = new URLSearchParams();
  if (params?.from) query.set('from', params.from);
  if (params?.to) query.set('to', params.to);
  const suffix = query.toString();
  return request(`/admin/scheduling/holidays${suffix ? `?${suffix}` : ''}`);
}

export function saveHoliday(payload: {
  holidayDate: string;
  holidayName?: string;
  holidayType?: string;
  enabled?: boolean;
}): Promise<HolidayItem> {
  return request('/admin/scheduling/holidays', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function deleteHolidays(ids: number[]): Promise<{ deletedCount: number }> {
  const query = new URLSearchParams();
  ids.forEach((id) => query.append('ids', String(id)));
  const suffix = query.toString();
  return request(`/admin/scheduling/holidays${suffix ? `?${suffix}` : ''}`, {
    method: 'DELETE',
  });
}

export function getScheduleCalendar(params?: {
  from?: string;
  to?: string;
  staffId?: number;
}): Promise<ScheduleCalendarItem[]> {
  const query = new URLSearchParams();
  if (params?.from) query.set('from', params.from);
  if (params?.to) query.set('to', params.to);
  if (params?.staffId) query.set('staffId', String(params.staffId));
  const suffix = query.toString();
  return request(`/admin/scheduling/calendar${suffix ? `?${suffix}` : ''}`);
}

export function assignSchedule(payload: {
  staffId: number;
  scheduleDate: string;
  shiftId: number;
  operatorId: number;
  noteText?: string;
}) {
  return request('/admin/scheduling/assign', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function updateSchedule(
  id: number,
  payload: { staffId: number; scheduleDate: string; shiftId: number; operatorId?: number; noteText?: string },
) {
  return request(`/admin/scheduling/schedules/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function deleteSchedule(id: number, operatorId?: number) {
  const query = new URLSearchParams();
  if (operatorId) query.set('operatorId', String(operatorId));
  const suffix = query.toString();
  return request(`/admin/scheduling/schedules/${id}${suffix ? `?${suffix}` : ''}`, {
    method: 'DELETE',
  });
}

export function batchAssignSchedule(payload: {
  staffIds: number[];
  scheduleDate: string;
  shiftId: number;
  operatorId: number;
}) {
  return request('/admin/scheduling/batch-assign', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function copyWeekSchedule(payload: { fromWeekStart: string; toWeekStart: string; operatorId: number }) {
  return request('/admin/scheduling/copy-week', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function lockHistorySchedule(payload: { lockBeforeDate: string; reason?: string; operatorId: number }) {
  return request('/admin/scheduling/lock-history', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function markScheduleOvertime(scheduleId: number, payload: { overtimeMinutes: number; operatorId: number; noteText?: string }) {
  return request(`/admin/scheduling/schedules/${scheduleId}/overtime`, {
    method: 'PATCH',
    body: JSON.stringify(payload),
  });
}

export function createSwapRequest(payload: {
  fromStaffId: number;
  toStaffId: number;
  fromScheduleId: number;
  toScheduleId: number;
  reasonText?: string;
}) {
  return request('/admin/scheduling/swap-requests', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function listSwapRequests(params?: { status?: string; page?: number; size?: number }): Promise<PagedResponse<ShiftSwapRequestItem>> {
  const query = new URLSearchParams();
  if (params?.status) query.set('status', params.status);
  if (params?.page !== undefined) query.set('page', String(params.page));
  if (params?.size !== undefined) query.set('size', String(params.size));
  const suffix = query.toString();
  return request(`/admin/scheduling/swap-requests${suffix ? `?${suffix}` : ''}`);
}

export function reviewSwapRequest(id: number, payload: { status: string; reviewerId: number; note?: string }) {
  return request(`/admin/scheduling/swap-requests/${id}/review`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function punchAttendance(payload: {
  staffId: number;
  attendanceDate: string;
  type: 'CHECK_IN' | 'CHECK_OUT';
  location?: string;
}): Promise<AttendanceRecordItem> {
  return request('/admin/scheduling/attendance/punch', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function listAttendance(params?: { from?: string; to?: string; staffId?: number }): Promise<AttendanceRecordItem[]> {
  const query = new URLSearchParams();
  if (params?.from) query.set('from', params.from);
  if (params?.to) query.set('to', params.to);
  if (params?.staffId) query.set('staffId', String(params.staffId));
  const suffix = query.toString();
  return request(`/admin/scheduling/attendance${suffix ? `?${suffix}` : ''}`);
}

export function sendAttendanceReminders(payload?: { scheduleDate?: string; beforeMinutes?: number }) {
  return request('/admin/scheduling/attendance/reminders/send', {
    method: 'POST',
    body: JSON.stringify(payload || {}),
  });
}

export function submitLeave(payload: {
  staffId: number;
  leaveType: string;
  startAt: string;
  endAt: string;
  reasonText?: string;
}): Promise<LeaveRequestItem> {
  return request('/admin/scheduling/leave-requests', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function listLeaveRequests(params?: {
  status?: string;
  staffId?: number;
  from?: string;
  to?: string;
  page?: number;
  size?: number;
}): Promise<PagedResponse<LeaveRequestItem>> {
  const query = new URLSearchParams();
  if (params?.status) query.set('status', params.status);
  if (params?.staffId) query.set('staffId', String(params.staffId));
  if (params?.from) query.set('from', params.from);
  if (params?.to) query.set('to', params.to);
  if (params?.page !== undefined) query.set('page', String(params.page));
  if (params?.size !== undefined) query.set('size', String(params.size));
  return request(`/admin/scheduling/leave-requests?${query.toString()}`);
}

export function reviewLeaveRequest(id: number, payload: { status: string; reviewerId: number; note?: string }): Promise<LeaveRequestItem> {
  return request(`/admin/scheduling/leave-requests/${id}/review`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function getLeaveStatistics(params?: { period?: 'DAY' | 'WEEK' | 'MONTH' | 'YEAR'; anchor?: string; status?: string }) {
  const query = new URLSearchParams();
  if (params?.period) query.set('period', params.period);
  if (params?.anchor) query.set('anchor', params.anchor);
  if (params?.status) query.set('status', params.status);
  const suffix = query.toString();
  return request<{
    period: 'DAY' | 'WEEK' | 'MONTH' | 'YEAR';
    from: string;
    to: string;
    totalLeaveCount: number;
    staffLeaveCount: Array<{ staffId: number; leaveCount: number }>;
  }>(`/admin/scheduling/leave-requests/statistics${suffix ? `?${suffix}` : ''}`);
}

export function getSchedulingStatistics(params?: { from?: string; to?: string }) {
  const query = new URLSearchParams();
  if (params?.from) query.set('from', params.from);
  if (params?.to) query.set('to', params.to);
  const suffix = query.toString();
  return request<{
    attendanceRate: number;
    totalWorkMinutes: number;
    totalOvertimeMinutes: number;
    leaveTypeCount: Record<string, number>;
    conflicts: Array<Record<string, unknown>>;
  }>(`/admin/scheduling/statistics${suffix ? `?${suffix}` : ''}`);
}

export function listScheduleConflicts(params?: { from?: string; to?: string }) {
  const query = new URLSearchParams();
  if (params?.from) query.set('from', params.from);
  if (params?.to) query.set('to', params.to);
  const suffix = query.toString();
  return request<Array<Record<string, unknown>>>(`/admin/scheduling/conflicts${suffix ? `?${suffix}` : ''}`);
}

export function updateAttendanceRecord(
  id: number,
  payload: {
    checkInAt?: string;
    checkOutAt?: string;
    checkInLocation?: string;
    checkOutLocation?: string;
    status?: string;
    abnormalReason?: string;
    overtimeMinutes?: number;
  },
  operatorId?: number,
): Promise<AttendanceRecordItem> {
  const query = new URLSearchParams();
  if (operatorId) query.set('operatorId', String(operatorId));
  const suffix = query.toString();
  return request(`/admin/scheduling/attendance/${id}${suffix ? `?${suffix}` : ''}`, {
    method: 'PATCH',
    body: JSON.stringify(payload),
  });
}

export function exportAttendance(params?: { from?: string; to?: string; staffId?: number }): Promise<{ fileName: string; content: string }> {
  const query = new URLSearchParams();
  if (params?.from) query.set('from', params.from);
  if (params?.to) query.set('to', params.to);
  if (params?.staffId) query.set('staffId', String(params.staffId));
  const suffix = query.toString();
  return request(`/admin/scheduling/attendance/export${suffix ? `?${suffix}` : ''}`);
}

export function listSchedulingReminders(params?: {
  userId?: number;
  remindType?: string;
  readFlag?: boolean;
  from?: string;
  to?: string;
  page?: number;
  size?: number;
}): Promise<PagedResponse<{
  id: number;
  userId: number;
  remindType: string;
  title: string;
  contentText: string;
  refType?: string;
  refId?: number;
  readFlag: boolean;
  readAt?: string;
  createdAt: string;
}>> {
  const query = new URLSearchParams();
  if (params?.userId) query.set('userId', String(params.userId));
  if (params?.remindType) query.set('remindType', params.remindType);
  if (params?.readFlag !== undefined) query.set('readFlag', String(params.readFlag));
  if (params?.from) query.set('from', params.from);
  if (params?.to) query.set('to', params.to);
  if (params?.page !== undefined) query.set('page', String(params.page));
  if (params?.size !== undefined) query.set('size', String(params.size));
  const suffix = query.toString();
  return request(`/admin/scheduling/reminders${suffix ? `?${suffix}` : ''}`);
}

export function sendBatchReminders(payload: {
  userIds: number[];
  remindType?: string;
  title: string;
  contentText: string;
  refType?: string;
  refId?: number;
}): Promise<{ sentCount: number }> {
  return request('/admin/scheduling/reminders/send-batch', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}
