import { theme as antdTheme } from 'antd';
import type { ThemeConfig } from 'antd';

export type AdminThemeMode = 'forest' | 'dark' | 'contrast';

export const ADMIN_THEME_STORAGE_KEY = 'oc-admin-theme';
export const DEFAULT_ADMIN_THEME: AdminThemeMode = 'forest';

export const ADMIN_THEME_OPTIONS: Array<{ label: string; value: AdminThemeMode }> = [
  { label: '\u68EE\u6797', value: 'forest' },
  { label: '\u6697\u591C', value: 'dark' },
  { label: '\u9AD8\u5BF9\u6BD4', value: 'contrast' },
];

export const ANTD_THEME_CONFIG: Record<AdminThemeMode, ThemeConfig> = {
  forest: {
    token: {
      colorPrimary: '#1677ff',
      colorSuccess: '#3bb346',
      colorInfo: '#1677ff',
      colorWarning: '#fa8c16',
      colorError: '#f5222d',
      borderRadius: 10,
      fontFamily: 'Inter, -apple-system, BlinkMacSystemFont, "Segoe UI", "PingFang SC", "Microsoft YaHei", sans-serif',
    },
  },
  dark: {
    algorithm: antdTheme.darkAlgorithm,
    token: {
      colorPrimary: '#54a9ff',
      colorSuccess: '#5ac46d',
      colorInfo: '#54a9ff',
      borderRadius: 10,
      fontFamily: 'Inter, -apple-system, BlinkMacSystemFont, "Segoe UI", "PingFang SC", "Microsoft YaHei", sans-serif',
    },
  },
  contrast: {
    token: {
      colorPrimary: '#0f4fff',
      colorSuccess: '#0c8841',
      colorWarning: '#b35a00',
      colorError: '#c61f1f',
      colorText: '#111111',
      colorBgBase: '#ffffff',
      borderRadius: 10,
      fontFamily: 'Inter, -apple-system, BlinkMacSystemFont, "Segoe UI", "PingFang SC", "Microsoft YaHei", sans-serif',
    },
  },
};

export function isAdminThemeMode(value: unknown): value is AdminThemeMode {
  return value === 'forest' || value === 'dark' || value === 'contrast';
}
