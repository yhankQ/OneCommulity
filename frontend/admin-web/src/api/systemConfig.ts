import { request } from './http';
import type { SystemConfigHistoryItem, SystemConfigItem } from './types';

export function adminListSystemConfigGroups(): Promise<Array<{ group: string; count: number }>> {
  return request('/admin/system-config/groups');
}

export function adminListSystemConfigItems(group?: string): Promise<SystemConfigItem[]> {
  const query = group ? `?group=${encodeURIComponent(group)}` : '';
  return request<SystemConfigItem[]>(`/admin/system-config/items${query}`);
}

export function adminSaveSystemConfigItems(items: Array<{
  configKey: string;
  configGroup?: string;
  valueType?: string;
  valueJson?: string;
  enabled?: boolean;
  remark?: string;
}>): Promise<SystemConfigItem[]> {
  return request<SystemConfigItem[]>('/admin/system-config/items', {
    method: 'POST',
    body: JSON.stringify({ items }),
  });
}

export function adminPublishSystemConfig(): Promise<{ published: boolean }> {
  return request('/admin/system-config/publish', {
    method: 'POST',
    body: JSON.stringify({}),
  });
}

export function adminListSystemConfigHistory(configKey: string): Promise<SystemConfigHistoryItem[]> {
  return request(`/admin/system-config/history?configKey=${encodeURIComponent(configKey)}`);
}

export function adminRollbackSystemConfig(configKey: string, versionNo: number): Promise<SystemConfigItem> {
  return request<SystemConfigItem>('/admin/system-config/rollback', {
    method: 'POST',
    body: JSON.stringify({ configKey, versionNo }),
  });
}
