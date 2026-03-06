import { request } from './http';
import type {
  AdminStaffCreateRequest,
  AdminStaffItem,
  AdminStaffStatusUpdateRequest,
  AdminStaffUpdateRequest,
  AdminRole,
  StaffStatus,
  PagedResponse,
  StaffOperationLog,
} from './types';

export function createStaff(payload: AdminStaffCreateRequest): Promise<AdminStaffItem> {
  return request<AdminStaffItem>('/admin/staff', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function listStaff(params?: {
  page?: number;
  size?: number;
  role?: AdminRole;
  status?: StaffStatus;
  keyword?: string;
}): Promise<PagedResponse<AdminStaffItem>> {
  const search = new URLSearchParams();
  if (params?.page !== undefined) search.set('page', String(params.page));
  if (params?.size !== undefined) search.set('size', String(params.size));
  if (params?.role) search.set('role', params.role);
  if (params?.status) search.set('status', params.status);
  if (params?.keyword) search.set('keyword', params.keyword);
  const query = search.toString();
  return request<PagedResponse<AdminStaffItem>>(`/admin/staff${query ? `?${query}` : ''}`);
}

export function getStaffById(id: number): Promise<AdminStaffItem> {
  return request<AdminStaffItem>(`/admin/staff/${id}`);
}

export function updateStaff(id: number, payload: AdminStaffUpdateRequest): Promise<AdminStaffItem> {
  return request<AdminStaffItem>(`/admin/staff/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function updateStaffStatus(
  id: number,
  payload: AdminStaffStatusUpdateRequest,
): Promise<AdminStaffItem> {
  return request<AdminStaffItem>(`/admin/staff/${id}/status`, {
    method: 'PATCH',
    body: JSON.stringify(payload),
  });
}

export function resetPassword(id: number, newPassword: string): Promise<void> {
  return request<void>(`/admin/staff/${id}/reset-password`, {
    method: 'POST',
    body: JSON.stringify({ newPassword }),
  });
}

export function deleteStaff(id: number): Promise<void> {
  return request<void>(`/admin/staff/${id}`, {
    method: 'DELETE',
  });
}

export function batchUpdateStatus(ids: number[], status: StaffStatus): Promise<void> {
  return request<void>(`/admin/staff/batch-status?status=${status}`, {
    method: 'POST',
    body: JSON.stringify(ids),
  });
}

export function getStaffLogs(
  staffId: number,
  page?: number,
  size?: number,
): Promise<PagedResponse<StaffOperationLog>> {
  const search = new URLSearchParams();
  if (page !== undefined) search.set('page', String(page));
  if (size !== undefined) search.set('size', String(size));
  const query = search.toString();
  return request<PagedResponse<StaffOperationLog>>(
    `/admin/staff/${staffId}/logs${query ? `?${query}` : ''}`,
  );
}

export function getAllStaffLogs(page?: number, size?: number): Promise<PagedResponse<StaffOperationLog>> {
  const search = new URLSearchParams();
  if (page !== undefined) search.set('page', String(page));
  if (size !== undefined) search.set('size', String(size));
  const query = search.toString();
  return request<PagedResponse<StaffOperationLog>>(`/admin/staff/logs${query ? `?${query}` : ''}`);
}

export function exportStaff(params?: {
  role?: AdminRole;
  status?: StaffStatus;
}): Promise<AdminStaffItem[]> {
  const search = new URLSearchParams();
  if (params?.role) search.set('role', params.role);
  if (params?.status) search.set('status', params.status);
  const query = search.toString();
  return request<AdminStaffItem[]>(`/admin/staff/export${query ? `?${query}` : ''}`);
}
