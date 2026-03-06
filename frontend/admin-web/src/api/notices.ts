import { request } from './http';
import type {
  NoticeAdminDetail,
  NoticeCreateRequest,
  NoticeHistoryItem,
  NoticeReaderPage,
  NoticeStats,
} from './types';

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

export function getNoticeStats(id: number): Promise<NoticeStats> {
  return request(`/notices/${id}/stats`);
}

export function getNoticeReaders(
  id: number,
  params?: { page?: number; size?: number; receiptType?: 'READ' | 'ACK'; keyword?: string },
): Promise<NoticeReaderPage> {
  const query = new URLSearchParams();
  if (params?.page !== undefined) query.set('page', String(params.page));
  if (params?.size !== undefined) query.set('size', String(params.size));
  if (params?.receiptType) query.set('receiptType', params.receiptType);
  if (params?.keyword) query.set('keyword', params.keyword);
  const suffix = query.toString();
  return request(`/notices/admin/${id}/readers${suffix ? `?${suffix}` : ''}`);
}

export function uploadNoticeAttachment(
  id: number,
  file: File,
  uploadedBy?: number,
): Promise<{ id: number; url: string; mediaType: 'IMAGE' | 'VIDEO' | 'FILE'; size: number; name: string }> {
  const formData = new FormData();
  formData.append('file', file);
  if (uploadedBy) {
    formData.append('uploadedBy', String(uploadedBy));
  }
  return request(`/notices/${id}/attachments`, {
    method: 'POST',
    body: formData,
  });
}
