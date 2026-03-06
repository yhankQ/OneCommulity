import { request } from './http';
import type { NoticeAdminDetail, NoticeCreateRequest, NoticeHistoryItem } from './types';

export function publishNotice(payload: NoticeCreateRequest): Promise<{
  noticeId: number;
  status: string;
  publishedAt: string;
}> {
  return request('/notices', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function listNoticeHistory(params?: {
  status?: string;
  level?: string;
  keyword?: string;
}): Promise<NoticeHistoryItem[]> {
  const query = new URLSearchParams();
  if (params?.status) {
    query.set('status', params.status);
  }
  if (params?.level) {
    query.set('level', params.level);
  }
  if (params?.keyword) {
    query.set('keyword', params.keyword);
  }
  const suffix = query.toString();
  return request(`/notices/admin/history${suffix ? `?${suffix}` : ''}`);
}

export function getNoticeAdminDetail(id: number): Promise<NoticeAdminDetail> {
  return request(`/notices/admin/${id}`);
}

export function revokeNotice(id: number, operatorId: number): Promise<NoticeHistoryItem> {
  return request(`/notices/${id}/revoke`, {
    method: 'POST',
    body: JSON.stringify({ operatorId }),
  });
}

export function publishDraftNotice(id: number, operatorId: number): Promise<NoticeHistoryItem> {
  return request(`/notices/${id}/publish`, {
    method: 'POST',
    body: JSON.stringify({ operatorId }),
  });
}

export function republishNotice(
  id: number,
  payload: { operatorId: number; effectiveStartAt: string; effectiveEndAt: string },
): Promise<NoticeHistoryItem> {
  return request(`/notices/${id}/republish`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function cloneNotice(
  id: number,
  payload: {
    operatorId: number;
    publisherId: number;
    status?: 'DRAFT' | 'PUBLISHED';
    effectiveStartAt?: string;
    effectiveEndAt?: string;
  },
): Promise<NoticeHistoryItem> {
  return request(`/notices/${id}/clone`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function deleteNotice(id: number, operatorId: number): Promise<void> {
  return request(`/notices/${id}?operatorId=${operatorId}`, {
    method: 'DELETE',
  });
}
