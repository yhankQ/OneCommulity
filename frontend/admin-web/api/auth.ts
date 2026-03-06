import { request } from './http';
import type {
  AdminLoginPayload,
  AdminPasswordLoginRequest,
  AdminWechatLoginRequest,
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
