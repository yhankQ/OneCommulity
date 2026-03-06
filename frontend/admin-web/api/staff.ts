import { request } from './http';
import type {
  AdminStaffCreateRequest,
  AdminStaffItem,
  AdminStaffStatusUpdateRequest,
  AdminRole,
  StaffStatus,
} from './types';

export function createStaff(payload: AdminStaffCreateRequest): Promise<AdminStaffItem> {
  return request<AdminStaffItem>('/admin/staff', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function listStaff(params?: { role?: AdminRole; status?: StaffStatus }): Promise<AdminStaffItem[]> {
  const search = new URLSearchParams();
  if (params?.role) {
    search.set('role', params.role);
  }
  if (params?.status) {
    search.set('status', params.status);
  }
  const query = search.toString();
  return request<AdminStaffItem[]>(`/admin/staff${query ? `?${query}` : ''}`);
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
