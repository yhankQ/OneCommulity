import { request } from './http';
import type {
  AuditDiffEntry,
  AuditEventItem,
  AuditLoginEventItem,
  AuditReplayNode,
  AuditRiskAlertItem,
  AuditSummary,
  PagedResponse,
} from './types';

function toQuery(params: Record<string, string | number | undefined | null | boolean>) {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value === undefined || value === null || value === '') return;
    search.set(key, String(value));
  });
  const query = search.toString();
  return query ? `?${query}` : '';
}

export function getAuditSummary(params?: { from?: string; to?: string }) {
  return request<AuditSummary>(`/admin/audit/summary${toQuery(params || {})}`);
}

export function listAuditEvents(params?: {
  from?: string;
  to?: string;
  module?: string;
  eventType?: string;
  action?: string;
  result?: string;
  riskLevel?: string;
  actorId?: number;
  targetType?: string;
  targetId?: number;
  keyword?: string;
  traceId?: string;
  page?: number;
  size?: number;
  sensitive?: boolean;
}) {
  return request<PagedResponse<AuditEventItem>>(`/admin/audit/events${toQuery(params || {})}`);
}

export function getAuditEventDetail(id: number, sensitive?: boolean) {
  return request<AuditEventItem>(`/admin/audit/events/${id}${toQuery({ sensitive })}`);
}

export function listAuditLoginEvents(params?: {
  from?: string;
  to?: string;
  userId?: number;
  mobile?: string;
  loginType?: string;
  result?: string;
  ipAddress?: string;
  page?: number;
  size?: number;
  sensitive?: boolean;
}) {
  return request<PagedResponse<AuditLoginEventItem>>(`/admin/audit/login-events${toQuery(params || {})}`);
}

export function listAuditRiskAlerts(params?: {
  status?: string;
  ruleCode?: string;
  riskLevel?: string;
  from?: string;
  to?: string;
  page?: number;
  size?: number;
}) {
  return request<PagedResponse<AuditRiskAlertItem>>(`/admin/audit/risk-alerts${toQuery(params || {})}`);
}

export function updateAuditRiskAlert(id: number, payload: {
  status: 'OPEN' | 'IGNORED' | 'RESOLVED';
  handlerId?: number;
  note?: string;
}) {
  return request<AuditRiskAlertItem>(`/admin/audit/risk-alerts/${id}`, {
    method: 'PATCH',
    body: JSON.stringify(payload),
  });
}

export function getAuditReplay(params?: {
  from?: string;
  to?: string;
  actorId?: number;
  actorRole?: string;
  module?: string;
  riskLevel?: string;
  traceId?: string;
}) {
  return request<AuditReplayNode[]>(`/admin/audit/replay${toQuery(params || {})}`);
}

export function getAuditDiff(eventId: number) {
  return request<AuditDiffEntry[]>(`/admin/audit/diff${toQuery({ eventId })}`);
}
