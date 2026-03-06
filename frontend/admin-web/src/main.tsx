import React from 'react';
import { createRoot } from 'react-dom/client';
import { App as AntApp, ConfigProvider } from 'antd';
import zhCN from 'antd/locale/zh_CN';
import { useEffect, useMemo, useState } from 'react';
import dayjs from 'dayjs';
import 'dayjs/locale/zh-cn';
import { App } from './App';
import {
  ADMIN_THEME_STORAGE_KEY,
  ANTD_THEME_CONFIG,
  DEFAULT_ADMIN_THEME,
  isAdminThemeMode,
  type AdminThemeMode,
} from './theme';
import './styles.css';

dayjs.locale('zh-cn');

function readInitialTheme(): AdminThemeMode {
  try {
    const raw = window.localStorage.getItem(ADMIN_THEME_STORAGE_KEY);
    if (isAdminThemeMode(raw)) return raw;
  } catch {
    // Ignore localStorage read errors
  }
  return DEFAULT_ADMIN_THEME;
}

function RootApp() {
  const [themeMode, setThemeMode] = useState<AdminThemeMode>(() => readInitialTheme());
  const antThemeConfig = useMemo(() => ANTD_THEME_CONFIG[themeMode], [themeMode]);

  useEffect(() => {
    document.documentElement.setAttribute('data-admin-theme', themeMode);
    try {
      window.localStorage.setItem(ADMIN_THEME_STORAGE_KEY, themeMode);
    } catch {
      // Ignore localStorage write errors
    }
  }, [themeMode]);

  return (
    <AntApp>
      <ConfigProvider locale={zhCN} theme={antThemeConfig}>
        <App themeMode={themeMode} onThemeModeChange={setThemeMode} />
      </ConfigProvider>
    </AntApp>
  );
}

createRoot(document.getElementById('root') as HTMLElement).render(
  <React.StrictMode>
    <RootApp />
  </React.StrictMode>,
);
