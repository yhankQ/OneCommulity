import { request } from './http';
import type {
  DepartmentCreateRequest,
  DepartmentItem,
  DepartmentStatusUpdateRequest,
  DepartmentUpdateRequest,
  PagedResponse,
  StaffStatus,
} from './types';

export function createDepartment(payload: DepartmentCreateRequest): Promise<DepartmentItem> {
  return request('/admin/departments', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function listDepartments(params?: {
  page?: number;
  size?: number;
  keyword?: string;
  status?: StaffStatus;
  parentId?: number;
}): Promise<PagedResponse<DepartmentItem>> {
  const query = new URLSearchParams();
  if (params?.page !== undefined) query.set('page', String(params.page));
  if (params?.size !== undefined) query.set('size', String(params.size));
  if (params?.keyword) query.set('keyword', params.keyword);
  if (params?.status) query.set('status', params.status);
  if (params?.parentId !== undefined) query.set('parentId', String(params.parentId));
  const suffix = query.toString();
  return request(`/admin/departments${suffix ? `?${suffix}` : ''}`);
}

export function getDepartmentById(id: number): Promise<DepartmentItem> {
  return request(`/admin/departments/${id}`);
}

export function updateDepartment(
  id: number,
  payload: DepartmentUpdateRequest,
): Promise<DepartmentItem> {
  return request(`/admin/departments/${id}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function updateDepartmentStatus(
  id: number,
  payload: DepartmentStatusUpdateRequest,
): Promise<DepartmentItem> {
  return request(`/admin/departments/${id}/status`, {
    method: 'PATCH',
    body: JSON.stringify(payload),
  });
}

export function deleteDepartment(id: number): Promise<void> {
  return request(`/admin/departments/${id}`, {
    method: 'DELETE',
  });
}
