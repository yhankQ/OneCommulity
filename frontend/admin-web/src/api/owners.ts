import { request } from './http';
import type {
  AdminOwnerCreateRequest,
  AdminOwnerItem,
  AdminOwnerTagUpdateRequest,
  AdminOwnerUpdateRequest,
  OwnerStatus,
  PagedResponse,
  StaffStatus,
} from './types';

export function listOwners(params?: {
  page?: number;
  size?: number;
  status?: OwnerStatus;
  keyword?: string;
  blacklisted?: boolean;
  favorite?: boolean;
}): Promise<PagedResponse<AdminOwnerItem>> {
  const search = new URLSearchParams();
  if (params?.page !== undefined) search.set('page', String(params.page));
  if (params?.size !== undefined) search.set('size', String(params.size));
  if (params?.status) search.set('status', params.status);
  if (params?.keyword) search.set('keyword', params.keyword);
  if (params?.blacklisted !== undefined) search.set('blacklisted', String(params.blacklisted));
  if (params?.favorite !== undefined) search.set('favorite', String(params.favorite));
  const query = search.toString();
  return request<PagedResponse<AdminOwnerItem>>(`/admin/owners${query ? `?${query}` : ''}`);
}

export function updateOwnerTags(
  ownerId: number,
  payload: AdminOwnerTagUpdateRequest,
): Promise<AdminOwnerItem> {
  return request<AdminOwnerItem>(`/admin/owners/${ownerId}/tags`, {
    method: 'PATCH',
    body: JSON.stringify(payload),
  });
}

export function createOwner(payload: AdminOwnerCreateRequest): Promise<AdminOwnerItem> {
  return request<AdminOwnerItem>('/admin/owners', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function updateOwner(ownerId: number, payload: AdminOwnerUpdateRequest): Promise<AdminOwnerItem> {
  return request<AdminOwnerItem>(`/admin/owners/${ownerId}`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function getOwnerById(ownerId: number): Promise<AdminOwnerItem> {
  return request<AdminOwnerItem>(`/admin/owners/${ownerId}`);
}

export function deleteOwner(ownerId: number): Promise<void> {
  return request<void>(`/admin/owners/${ownerId}`, {
    method: 'DELETE',
  });
}

export function exportOwners(params?: {
  status?: StaffStatus;
  keyword?: string;
  blacklisted?: boolean;
  favorite?: boolean;
}): Promise<AdminOwnerItem[]> {
  const search = new URLSearchParams();
  if (params?.status) search.set('status', params.status);
  if (params?.keyword) search.set('keyword', params.keyword);
  if (params?.blacklisted !== undefined) search.set('blacklisted', String(params.blacklisted));
  if (params?.favorite !== undefined) search.set('favorite', String(params.favorite));
  const query = search.toString();
  return request<AdminOwnerItem[]>(`/admin/owners/export${query ? `?${query}` : ''}`);
}
