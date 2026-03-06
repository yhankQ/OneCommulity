import { request } from './http';
import type {
  AdminLoginPayload,
  LoginLogItem,
  AdminWechatBindMobileRequest,
  AdminWechatCodeLoginRequest,
  AdminPasswordLoginRequest,
  PagedResponse,
  AdminWechatLoginRequest,
  WechatAuthorizeUrlPayload,
} from './types';

export function passwordLogin(payload: AdminPasswordLoginRequest): Promise<AdminLoginPayload> {
  return request<AdminLoginPayload>('/admin/auth/password-login', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function wechatLogin(payload: AdminWechatLoginRequest): Promise<AdminLoginPayload> {
  return request<AdminLoginPayload>('/admin/auth/wechat-login', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function getWechatAuthorizeUrl(state?: string): Promise<WechatAuthorizeUrlPayload> {
  const query = new URLSearchParams();
  if (state) query.set('state', state);
  const suffix = query.toString();
  return request<WechatAuthorizeUrlPayload>(`/admin/auth/wechat-authorize-url${suffix ? `?${suffix}` : ''}`);
}

export function wechatCodeLogin(payload: AdminWechatCodeLoginRequest): Promise<AdminLoginPayload> {
  return request<AdminLoginPayload>('/admin/auth/wechat-code-login', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function wechatBindMobile(payload: AdminWechatBindMobileRequest): Promise<AdminLoginPayload> {
  return request<AdminLoginPayload>('/admin/auth/wechat-bind-mobile', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function getLoginLogs(params?: {
  page?: number;
  size?: number;
  role?: string;
}): Promise<PagedResponse<LoginLogItem>> {
  const query = new URLSearchParams();
  if (params?.page !== undefined) query.set('page', String(params.page));
  if (params?.size !== undefined) query.set('size', String(params.size));
  if (params?.role) query.set('role', params.role);
  const suffix = query.toString();
  return request<PagedResponse<LoginLogItem>>(`/admin/auth/login-logs${suffix ? `?${suffix}` : ''}`);
}

export function getCurrentAdmin(userId: number): Promise<{
  userId: number;
  name: string;
  role: string;
  mobile?: string;
  lastLoginAt?: string;
}> {
  return request(`/admin/auth/me?userId=${userId}`);
}

export function changeAdminPassword(payload: {
  userId: number;
  oldPassword: string;
  newPassword: string;
}): Promise<void> {
  return request<void>('/admin/auth/change-password', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}
