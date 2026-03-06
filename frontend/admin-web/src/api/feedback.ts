import { request } from './http';
import type { OwnerFeedbackDetail, OwnerFeedbackItem, PagedResponse } from './types';

export function listAdminFeedback(params?: {
  status?: string;
  type?: string;
  urgency?: string;
  keyword?: string;
  location?: string;
  quickFilter?: 'TODAY_NEW' | 'PENDING' | 'OVERTIME';
  page?: number;
  size?: number;
}): Promise<PagedResponse<OwnerFeedbackItem>> {
  const query = new URLSearchParams();
  if (params?.status) query.set('status', params.status);
  if (params?.type) query.set('type', params.type);
  if (params?.urgency) query.set('urgency', params.urgency);
  if (params?.keyword) query.set('keyword', params.keyword);
  if (params?.location) query.set('location', params.location);
  if (params?.quickFilter) query.set('quickFilter', params.quickFilter);
  if (params?.page !== undefined) query.set('page', String(params.page));
  if (params?.size !== undefined) query.set('size', String(params.size));
  const suffix = query.toString();
  return request(`/admin/feedback${suffix ? `?${suffix}` : ''}`);
}

export function getAdminFeedbackDetail(id: number): Promise<OwnerFeedbackDetail> {
  return request(`/admin/feedback/${id}`);
}

export function acceptFeedback(id: number, payload: { operatorId: number; assigneeId?: number; assigneeName?: string; noteText?: string }) {
  return request(`/admin/feedback/${id}/accept`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function assignFeedback(id: number, payload: { operatorId: number; assigneeId: number; assigneeName?: string; noteText?: string }) {
  return request(`/admin/feedback/${id}/assign`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function processFeedback(id: number, payload: { operatorId: number; operatorName?: string; contentText: string; nextStatus?: string; attachmentUrls?: string[] }) {
  return request(`/admin/feedback/${id}/process`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function replyFeedback(id: number, payload: { operatorId: number; operatorName?: string; contentText: string; privateReply?: boolean; attachmentUrls?: string[] }) {
  return request(`/admin/feedback/${id}/reply`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function closeFeedback(id: number, payload: { operatorId: number; operatorName?: string; summaryText?: string }) {
  return request(`/admin/feedback/${id}/close`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function rejectFeedback(id: number, payload: { operatorId: number; operatorName?: string; reasonText: string }) {
  return request(`/admin/feedback/${id}/reject`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function batchAssignFeedback(payload: { ids: number[]; operatorId: number; assigneeId: number; assigneeName?: string; noteText?: string }) {
  return request('/admin/feedback/batch-assign', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function batchCloseFeedback(payload: { ids: number[]; operatorId: number; operatorName?: string; summaryText?: string }) {
  return request('/admin/feedback/batch-close', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function convertFeedbackToWorkOrder(id: number, operatorId: number) {
  return request(`/admin/feedback/${id}/to-work-order?operatorId=${operatorId}`, { method: 'POST' });
}

export function getFeedbackStatsSummary(params?: { from?: string; to?: string }) {
  const query = new URLSearchParams();
  if (params?.from) query.set('from', params.from);
  if (params?.to) query.set('to', params.to);
  return request(`/admin/feedback/stats/summary${query.toString() ? `?${query.toString()}` : ''}`);
}

export function getFeedbackStatsTrend(params?: { from?: string; to?: string; granularity?: 'DAY' | 'WEEK' | 'MONTH' }) {
  const query = new URLSearchParams();
  if (params?.from) query.set('from', params.from);
  if (params?.to) query.set('to', params.to);
  if (params?.granularity) query.set('granularity', params.granularity);
  return request(`/admin/feedback/stats/trend${query.toString() ? `?${query.toString()}` : ''}`);
}

export function getFeedbackTypeDistribution(params?: { from?: string; to?: string }) {
  const query = new URLSearchParams();
  if (params?.from) query.set('from', params.from);
  if (params?.to) query.set('to', params.to);
  return request(`/admin/feedback/stats/type-distribution${query.toString() ? `?${query.toString()}` : ''}`);
}

export function getFeedbackHotspots(params?: { from?: string; to?: string }) {
  const query = new URLSearchParams();
  if (params?.from) query.set('from', params.from);
  if (params?.to) query.set('to', params.to);
  return request(`/admin/feedback/stats/hotspots${query.toString() ? `?${query.toString()}` : ''}`);
}

export function getFeedbackStaffBenchmark(params?: { from?: string; to?: string }) {
  const query = new URLSearchParams();
  if (params?.from) query.set('from', params.from);
  if (params?.to) query.set('to', params.to);
  return request(`/admin/feedback/stats/staff-benchmark${query.toString() ? `?${query.toString()}` : ''}`);
}

export function listFeedbackTypeConfig(enabledOnly?: boolean) {
  return request(`/admin/feedback/configs/types${enabledOnly !== undefined ? `?enabledOnly=${enabledOnly}` : ''}`);
}

export function saveFeedbackTypeConfig(payload: {
  id?: number;
  typeCode: string;
  subTypeCode: string;
  subTypeName: string;
  enabled?: boolean;
  sortNo?: number;
}) {
  return request('/admin/feedback/configs/types', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function listFeedbackProcessConfig() {
  return request('/admin/feedback/configs/process');
}

export function saveFeedbackProcessConfig(payload: {
  typeCode: string;
  limitHours: number;
  urgeMaxCount: number;
  overtimeAutoRemind: boolean;
  overtimeAutoEscalate: boolean;
}) {
  return request('/admin/feedback/configs/process', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function listFeedbackReplyTemplates(enabledOnly?: boolean) {
  return request(`/admin/feedback/configs/reply-templates${enabledOnly !== undefined ? `?enabledOnly=${enabledOnly}` : ''}`);
}

export function saveFeedbackReplyTemplate(payload: {
  id?: number;
  templateName: string;
  templateText: string;
  enabled?: boolean;
  sortNo?: number;
}) {
  return request('/admin/feedback/configs/reply-templates', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}
