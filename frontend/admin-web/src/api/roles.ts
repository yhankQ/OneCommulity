import { request } from './http';
import type {
  PagedResponse,
  RoleCreateRequest,
  RoleItem,
  RoleStatusUpdateRequest,
  RoleUpdateRequest,
  StaffStatus,
} from './types';

export function createRole(payload: RoleCreateRequest): Promise<RoleItem> {
  return request('/admin/roles', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function listRoles(params?: {
  page?: number;
  size?: number;
  keyword?: string;
  status?: StaffStatus;
}): Promise<PagedResponse<RoleItem>> {
  const query = new URLSearchParams();
  if (params?.page !== undefined) query.set('page', String(params.page));
  if (params?.size !== undefined) query.set('size', String(params.size));
  if (params?.keyword) query.set('keyword', params.keyword);
  if (params?.status) query.set('status', params.status);
  const suffix = query.toString();
  return request(`/admin/roles${suffix ? `?${suffix}` : ''}`);
}

export function getRoleById(id: number): Promise<RoleItem> {
  return request(`/admin/roles/${id}`);
}

export function updateRole(id: number, payload: RoleUpdateRequest): Promise<RoleItem> {
  return request(`/admin/roles/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function updateRoleStatus(id: number, payload: RoleStatusUpdateRequest): Promise<RoleItem> {
  return request(`/admin/roles/${id}/status`, {
    method: 'PATCH',
    body: JSON.stringify(payload),
  });
}

export function deleteRole(id: number): Promise<void> {
  return request(`/admin/roles/${id}`, {
    method: 'DELETE',
  });
}
