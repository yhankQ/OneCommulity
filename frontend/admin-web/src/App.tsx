import {
  AlertOutlined,
  ApartmentOutlined,
  AuditOutlined,
  BarChartOutlined,
  BgColorsOutlined,
  BellOutlined,
  CalendarOutlined,
  CarOutlined,
  ColumnHeightOutlined,
  CompassOutlined,
  DownOutlined,
  FileTextOutlined,
  IdcardOutlined,
  LockOutlined,
  LogoutOutlined,
  MenuOutlined,
  MenuFoldOutlined,
  MenuUnfoldOutlined,
  NotificationOutlined,
  SearchOutlined,
  SafetyCertificateOutlined,
  ScheduleOutlined,
  ShopOutlined,
  TeamOutlined,
  ToolOutlined,
  UserOutlined,
} from '@ant-design/icons';
import { Avatar, Badge, Button, Descriptions, Drawer, Dropdown, Form, Grid, Input, Layout, List, Menu, Modal, Space, Spin, Tag, Tooltip, Typography, message } from 'antd';
import type { MenuProps } from 'antd';
import dayjs from 'dayjs';
import { Suspense, lazy, useEffect, useMemo, useState } from 'react';
import { changeAdminPassword, getCurrentAdmin } from './api/auth';
import { getReminderUnreadCount, listReminders, markReminderRead } from './api/reminder';
import { adminGlobalSearch } from './api/search';
import type { GlobalSearchResult, ReminderItem } from './api/types';
import { LoginPage } from './pages/LoginPage';
import { clearSession, readSession, writeSession } from './session';
import { ADMIN_THEME_OPTIONS, type AdminThemeMode } from './theme';

const NoticePublishPage = lazy(() => import('./pages/NoticePublishPage').then((m) => ({ default: m.NoticePublishPage })));
const WorkOrderKanbanPage = lazy(() => import('./pages/WorkOrderKanbanPage').then((m) => ({ default: m.WorkOrderKanbanPage })));
const FeedbackManagementPage = lazy(() => import('./pages/FeedbackManagementPage').then((m) => ({ default: m.FeedbackManagementPage })));
const StaffManagementPage = lazy(() => import('./pages/StaffManagementPage').then((m) => ({ default: m.StaffManagementPage })));
const OwnerManagementPage = lazy(() => import('./pages/OwnerManagementPage').then((m) => ({ default: m.OwnerManagementPage })));
const DepartmentManagementPage = lazy(() => import('./pages/DepartmentManagementPage').then((m) => ({ default: m.DepartmentManagementPage })));
const RoleManagementPage = lazy(() => import('./pages/RoleManagementPage').then((m) => ({ default: m.RoleManagementPage })));
const ServiceRatingPage = lazy(() => import('./pages/ServiceRatingPage').then((m) => ({ default: m.ServiceRatingPage })));
const DataDashboardPage = lazy(() => import('./pages/DataDashboardPage').then((m) => ({ default: m.DataDashboardPage })));
const SystemLogPage = lazy(() => import('./pages/SystemLogPage').then((m) => ({ default: m.SystemLogPage })));
const SchedulingManagementPage = lazy(() => import('./pages/SchedulingManagementPage').then((m) => ({ default: m.SchedulingManagementPage })));
const VehicleManagementPage = lazy(() => import('./pages/VehicleManagementPage').then((m) => ({ default: m.VehicleManagementPage })));
const ParkingSpaceManagementPage = lazy(() => import('./pages/ParkingSpaceManagementPage').then((m) => ({ default: m.ParkingSpaceManagementPage })));
const VehicleAlertPage = lazy(() => import('./pages/VehicleAlertPage').then((m) => ({ default: m.VehicleAlertPage })));
const ParkingOperationsPage = lazy(() => import('./pages/ParkingOperationsPage').then((m) => ({ default: m.ParkingOperationsPage })));
const AiProviderPage = lazy(() => import('./pages/AiProviderPage').then((m) => ({ default: m.AiProviderPage })));
const RevenueOpsPage = lazy(() => import('./pages/RevenueOpsPage').then((m) => ({ default: m.RevenueOpsPage })));
const SystemConfigPage = lazy(() => import('./pages/SystemConfigPage').then((m) => ({ default: m.SystemConfigPage })));
const PerfDashboardPage = lazy(() => import('./pages/PerfDashboardPage').then((m) => ({ default: m.PerfDashboardPage })));

type PageKey =
  | 'notice'
  | 'workorder'
  | 'feedback'
  | 'staff'
  | 'owner'
  | 'department'
  | 'role'
  | 'rating'
  | 'dashboard'
  | 'logs'
  | 'scheduling'
  | 'vehicle'
  | 'parking-space'
  | 'vehicle-alert'
  | 'parking-ops'
  | 'revenue-ops'
  | 'ai-provider'
  | 'system-config'
  | 'perf';

const ALL_PAGE_KEYS: PageKey[] = [
  'notice',
  'workorder',
  'feedback',
  'staff',
  'owner',
  'department',
  'role',
  'rating',
  'dashboard',
  'logs',
  'scheduling',
  'vehicle',
  'parking-space',
  'vehicle-alert',
  'parking-ops',
  'revenue-ops',
  'ai-provider',
  'system-config',
  'perf',
];

const ROLE_DEFAULT_HOME: Record<string, PageKey> = {
  ADMIN: 'dashboard',
  MANAGER: 'dashboard',
  STAFF: 'workorder',
};

const ROLE_LABEL_MAP: Record<string, string> = {
  ADMIN: '系统管理员',
  MANAGER: '项目经理',
  STAFF: '物业员工',
  OWNER: '业主',
};

function isPageKey(value: unknown): value is PageKey {
  return typeof value === 'string' && (ALL_PAGE_KEYS as string[]).includes(value);
}

function roleLabel(role?: string): string {
  const code = String(role || '').toUpperCase();
  return ROLE_LABEL_MAP[code] || role || '-';
}

const menuItems: Array<{ key: PageKey; label: string; icon: React.ReactNode }> = [
  { key: 'dashboard', label: '数据看板', icon: <BarChartOutlined /> },
  { key: 'notice', label: '公告发布', icon: <FileTextOutlined /> },
  { key: 'workorder', label: '工单看板', icon: <ToolOutlined /> },
  { key: 'feedback', label: '投诉建议', icon: <AlertOutlined /> },
  { key: 'rating', label: '服务评分榜', icon: <SafetyCertificateOutlined /> },
  { key: 'scheduling', label: '排班管理', icon: <CalendarOutlined /> },
  { key: 'vehicle', label: '车辆管理', icon: <CarOutlined /> },
  { key: 'parking-space', label: '车位管理', icon: <IdcardOutlined /> },
  { key: 'parking-ops', label: '停车运营', icon: <BarChartOutlined /> },
  { key: 'vehicle-alert', label: '车辆告警', icon: <AlertOutlined /> },
  { key: 'revenue-ops', label: '经营增收', icon: <ShopOutlined /> },
  { key: 'perf', label: '性能看板', icon: <BarChartOutlined /> },
  { key: 'staff', label: '人员管理', icon: <TeamOutlined /> },
  { key: 'owner', label: '业主管理', icon: <UserOutlined /> },
  { key: 'department', label: '部门管理', icon: <ApartmentOutlined /> },
  { key: 'role', label: '角色管理', icon: <AuditOutlined /> },
  { key: 'system-config', label: '系统参数中心', icon: <ToolOutlined /> },
  { key: 'ai-provider', label: 'AI配置', icon: <LockOutlined /> },
  { key: 'logs', label: '系统日志', icon: <FileTextOutlined /> },
];

const menuGroups: Array<{ key: string; label: string; children: PageKey[] }> = [
  { key: 'group-center', label: '运营中心', children: ['dashboard', 'notice', 'revenue-ops', 'parking-ops'] },
  { key: 'group-service', label: '客服与工单', children: ['workorder', 'feedback', 'rating'] },
  { key: 'group-schedule', label: '排班与考勤', children: ['scheduling'] },
  { key: 'group-assets', label: '车辆与车位', children: ['vehicle', 'parking-space', 'vehicle-alert'] },
  { key: 'group-org', label: '组织与权限', children: ['staff', 'owner', 'department', 'role'] },
  { key: 'group-system', label: '平台设置', children: ['system-config', 'perf', 'ai-provider', 'logs'] },
];

const pageTitleMap: Record<PageKey, string> = {
  notice: '公告发布',
  workorder: '工单看板',
  feedback: '投诉建议',
  dashboard: '数据看板',
  staff: '人员管理',
  owner: '业主管理',
  rating: '服务评分榜',
  department: '部门管理',
  role: '角色管理',
  logs: '系统日志',
  scheduling: '排班管理',
  'ai-provider': 'AI配置',
  vehicle: '车辆管理',
  'parking-space': '车位管理',
  'parking-ops': '停车运营',
  'vehicle-alert': '车辆告警',
  'revenue-ops': '经营增收',
  'system-config': '系统参数中心',
  perf: '性能看板',
};


const REMINDER_TYPE_LABEL_MAP: Record<string, string> = {
  MANUAL_NOTIFY: '通用通知',
  ATTENDANCE_REMINDER: '考勤提醒',
  LEAVE_REVIEW: '请假审批通知',
  SCHEDULE_PUBLISHED: '排班发布通知',
};

interface AdminProfile {
  userId: number;
  name: string;
  role: string;
  mobile?: string;
  lastLoginAt?: string;
}

interface AppProps {
  themeMode: AdminThemeMode;
  onThemeModeChange: (mode: AdminThemeMode) => void;
}

type DensityMode = 'comfortable' | 'compact';
const ADMIN_DENSITY_STORAGE_KEY = 'oc-admin-density';
const ADMIN_SIDER_COLLAPSED_STORAGE_KEY = 'oc-admin-sider-collapsed';

export function App({ themeMode, onThemeModeChange }: AppProps) {
  const [msgApi, contextHolder] = message.useMessage();
  const [session, setSession] = useState(readSession());
  const [activePage, setActivePage] = useState<PageKey>('workorder');
  const [mobileNavOpen, setMobileNavOpen] = useState(false);
  const [reminderOpen, setReminderOpen] = useState(false);
  const [unreadCount, setUnreadCount] = useState(0);
  const [reminders, setReminders] = useState<ReminderItem[]>([]);
  const [menuKeyword, setMenuKeyword] = useState('');
  const [openMenuGroups, setOpenMenuGroups] = useState<string[]>([]);
  const [profileOpen, setProfileOpen] = useState(false);
  const [passwordOpen, setPasswordOpen] = useState(false);
  const [profileLoading, setProfileLoading] = useState(false);
  const [passwordSaving, setPasswordSaving] = useState(false);
  const [profile, setProfile] = useState<AdminProfile | null>(null);
  const [commandOpen, setCommandOpen] = useState(false);
  const [commandKeyword, setCommandKeyword] = useState('');
  const [remoteSearchLoading, setRemoteSearchLoading] = useState(false);
  const [remoteSearchItems, setRemoteSearchItems] = useState<GlobalSearchResult[]>([]);
  const [densityMode, setDensityMode] = useState<DensityMode>(() => {
    if (typeof window === 'undefined') return 'comfortable';
    const raw = window.localStorage.getItem(ADMIN_DENSITY_STORAGE_KEY);
    return raw === 'compact' ? 'compact' : 'comfortable';
  });
  const [siderCollapsed, setSiderCollapsed] = useState<boolean>(() => {
    if (typeof window === 'undefined') return false;
    return window.localStorage.getItem(ADMIN_SIDER_COLLAPSED_STORAGE_KEY) === '1';
  });
  const [passwordForm] = Form.useForm<{ oldPassword: string; newPassword: string; confirmPassword: string }>();
  const screens = Grid.useBreakpoint();
  const isMobile = !screens.md;

  const reminderTypeIcon = (type?: string) => {
    if (!type) return <NotificationOutlined />;
    if (type.includes('WORK_ORDER')) return <ToolOutlined />;
    if (type.includes('VEHICLE') || type.includes('SPACE')) return <CarOutlined />;
    if (type.includes('SCHEDULE') || type.includes('ATTENDANCE')) return <ScheduleOutlined />;
    if (type.includes('ALERT') || type.includes('FEEDBACK')) return <AlertOutlined />;
    return <NotificationOutlined />;
  };

  const reminderTypeText = (type?: string) => {
    if (!type) return '通知';
    return REMINDER_TYPE_LABEL_MAP[type] || '其他通知';
  };

  const pageNode = useMemo(() => {
    switch (activePage) {
      case 'workorder':
        return <WorkOrderKanbanPage />;
      case 'feedback':
        return <FeedbackManagementPage />;
      case 'staff':
        return <StaffManagementPage />;
      case 'scheduling':
        return <SchedulingManagementPage />;
      case 'vehicle':
        return <VehicleManagementPage />;
      case 'parking-space':
        return <ParkingSpaceManagementPage />;
      case 'vehicle-alert':
        return <VehicleAlertPage />;
      case 'parking-ops':
        return <ParkingOperationsPage />;
      case 'ai-provider':
        return <AiProviderPage />;
      case 'revenue-ops':
        return <RevenueOpsPage />;
      case 'system-config':
        return <SystemConfigPage />;
      case 'perf':
        return <PerfDashboardPage />;
      case 'dashboard':
        return <DataDashboardPage />;
      case 'owner':
        return <OwnerManagementPage />;
      case 'rating':
        return <ServiceRatingPage />;
      case 'department':
        return <DepartmentManagementPage />;
      case 'role':
        return <RoleManagementPage />;
      case 'logs':
        return <SystemLogPage />;
      case 'notice':
      default:
        return <NoticePublishPage session={session} />;
    }
  }, [activePage, session]);

  const loadReminderState = async () => {
    if (!session) return;
    try {
      const [countData, listData] = await Promise.all([
        getReminderUnreadCount(session.userId),
        listReminders({ userId: session.userId, page: 0, size: 20 }),
      ]);
      setUnreadCount(countData.unreadCount || 0);
      setReminders(listData.content || []);
    } catch {
      setUnreadCount(0);
      setReminders([]);
    }
  };

  const handleOpenReminder = async () => {
    setReminderOpen(true);
    if (!session || unreadCount <= 0) return;
    try {
      await markReminderRead(session.userId);
      await loadReminderState();
    } catch {
      // ignore read failures, keep drawer available
    }
  };

  useEffect(() => {
    if (!session) return;
    void loadReminderState();
    const timer = window.setInterval(() => void loadReminderState(), 15000);
    return () => window.clearInterval(timer);
  }, [session?.userId]);

  const handleLogout = () => {
    clearSession();
    setSession(null);
    setProfile(null);
    setProfileOpen(false);
    setPasswordOpen(false);
    passwordForm.resetFields();
  };

  const loadProfile = async () => {
    if (!session?.userId) return;
    setProfileLoading(true);
    try {
      const data = await getCurrentAdmin(session.userId);
      setProfile(data);
      setSession((prev) => {
        if (!prev) return prev;
        const next = {
          ...prev,
          name: data?.name || prev.name,
          role: data?.role || prev.role,
        };
        writeSession(next);
        return next;
      });
    } catch (error) {
      msgApi.error((error as Error).message || '加载个人信息失败');
    } finally {
      setProfileLoading(false);
    }
  };

  useEffect(() => {
    if (!session?.userId) return;
    void loadProfile();
  }, [session?.userId]);

  const allowedPagesByRole: Record<string, PageKey[]> = {
    ADMIN: ['workorder', 'feedback', 'dashboard', 'notice', 'vehicle', 'parking-space', 'parking-ops', 'vehicle-alert', 'revenue-ops', 'perf', 'scheduling', 'system-config', 'ai-provider', 'staff', 'owner', 'rating', 'department', 'role', 'logs'],
    MANAGER: ['workorder', 'feedback', 'dashboard', 'notice', 'vehicle', 'parking-space', 'parking-ops', 'vehicle-alert', 'revenue-ops', 'perf', 'scheduling', 'ai-provider', 'staff', 'owner', 'rating', 'logs'],
    STAFF: ['workorder', 'feedback', 'dashboard', 'notice', 'vehicle-alert', 'scheduling', 'rating', 'logs'],
  };
  const allowedKeys = useMemo(() => allowedPagesByRole[session?.role ?? 'STAFF'] || allowedPagesByRole.STAFF, [session?.role]);
  const menuItemMap = useMemo(() => new Map(menuItems.map((item) => [item.key, item])), []);
  const keyword = menuKeyword.trim().toLowerCase();
  const visibleGroupItems = useMemo(() => {
    return menuGroups
      .map((group) => {
        const children = group.children
          .filter((key) => allowedKeys.includes(key))
          .map((key) => menuItemMap.get(key))
          .filter((item): item is NonNullable<typeof item> => !!item)
          .filter((item) => {
            if (!keyword) return true;
            return item.label.toLowerCase().includes(keyword) || item.key.toLowerCase().includes(keyword);
          });
        return { ...group, children };
      })
      .filter((group) => group.children.length > 0);
  }, [allowedKeys, keyword, menuItemMap]);
  const availablePageKeys = useMemo(() => visibleGroupItems.flatMap((group) => group.children.map((item) => item.key)), [visibleGroupItems]);
  const quickSwitchOptions = useMemo(
    () => availablePageKeys.map((key) => ({ value: key, label: pageTitleMap[key] })),
    [availablePageKeys],
  );
  const quickSwitchMenuItems: MenuProps['items'] = useMemo(
    () =>
      quickSwitchOptions.map((item) => ({
        key: item.value,
        label: item.label,
      })),
    [quickSwitchOptions],
  );
  const themeMenuItems: MenuProps['items'] = useMemo(
    () =>
      ADMIN_THEME_OPTIONS.map((item) => ({
        key: item.value,
        label: item.label,
      })),
    [],
  );
  const densityMenuItems: MenuProps['items'] = [
    { key: 'comfortable', label: '舒适密度' },
    { key: 'compact', label: '紧凑密度' },
  ];
  const navigateToPage = (key: PageKey, closeMobileNav = false) => {
    setActivePage(key);
    if (closeMobileNav) setMobileNavOpen(false);
  };
  const openTargetBySearch = (item: GlobalSearchResult) => {
    const key = item.pageKey;
    if (!isPageKey(key)) {
      msgApi.warning('目标页面暂不支持跳转');
      return;
    }
    navigateToPage(key);
    window.setTimeout(() => {
      window.dispatchEvent(
        new CustomEvent('oc-admin-open-target', {
          detail: {
            pageKey: key,
            targetId: item.targetId,
            type: item.type,
            source: 'global-search',
          },
        }),
      );
    }, 80);
  };
  const commandActions = useMemo(
    () => [
      ...quickSwitchOptions.map((item) => ({
        key: `page:${item.value}`,
        label: item.label,
        hint: '模块',
        run: () => navigateToPage(item.value as PageKey),
      })),
      {
        key: 'action:profile',
        label: '个人信息',
        hint: '操作',
        run: () => {
          setProfileOpen(true);
          void loadProfile();
        },
      },
      {
        key: 'action:password',
        label: '修改密码',
        hint: '操作',
        run: () => {
          passwordForm.resetFields();
          setPasswordOpen(true);
        },
      },
      {
        key: 'action:reminder',
        label: '打开消息提醒',
        hint: '操作',
        run: () => { void handleOpenReminder(); },
      },
    ],
    [quickSwitchOptions],
  );
  const filteredCommandActions = useMemo(() => {
    const keyword = commandKeyword.trim().toLowerCase();
    if (!keyword) return commandActions;
    return commandActions.filter((item) => item.label.toLowerCase().includes(keyword) || item.hint.toLowerCase().includes(keyword));
  }, [commandActions, commandKeyword]);

  useEffect(() => {
    if (!commandOpen) {
      setRemoteSearchItems([]);
      setRemoteSearchLoading(false);
      return;
    }
    const keyword = commandKeyword.trim();
    if (keyword.length < 2) {
      setRemoteSearchItems([]);
      setRemoteSearchLoading(false);
      return;
    }
    const timer = window.setTimeout(async () => {
      setRemoteSearchLoading(true);
      try {
        const result = await adminGlobalSearch(keyword, 6);
        setRemoteSearchItems(result?.items || []);
      } catch {
        setRemoteSearchItems([]);
      } finally {
        setRemoteSearchLoading(false);
      }
    }, 300);
    return () => window.clearTimeout(timer);
  }, [commandKeyword, commandOpen]);

  useEffect(() => {
    if (!allowedKeys.includes(activePage)) {
      navigateToPage(allowedKeys[0]);
    }
  }, [activePage, allowedKeys]);

  useEffect(() => {
    if (!session?.userId) return;
    const roleKey = session.role || 'STAFF';
    const defaultPage = ROLE_DEFAULT_HOME[roleKey] || ROLE_DEFAULT_HOME.STAFF;
    if (allowedKeys.includes(defaultPage)) {
      navigateToPage(defaultPage);
      return;
    }
    if (allowedKeys[0]) navigateToPage(allowedKeys[0]);
  }, [session?.userId]);

  useEffect(() => {
    if (menuKeyword.trim()) {
      setOpenMenuGroups(visibleGroupItems.map((group) => group.key));
      return;
    }
    setOpenMenuGroups((current) => {
      const valid = current.filter((key) => visibleGroupItems.some((group) => group.key === key));
      return valid.length > 0 ? valid : visibleGroupItems.map((group) => group.key);
    });
  }, [menuKeyword, visibleGroupItems]);
  useEffect(() => {
    try {
      window.localStorage.setItem(ADMIN_DENSITY_STORAGE_KEY, densityMode);
    } catch {
      // ignore
    }
  }, [densityMode]);

  useEffect(() => {
    try {
      window.localStorage.setItem(ADMIN_SIDER_COLLAPSED_STORAGE_KEY, siderCollapsed ? '1' : '0');
    } catch {
      // ignore
    }
  }, [siderCollapsed]);
  useEffect(() => {
    const onKeyDown = (event: KeyboardEvent) => {
      if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === 'k') {
        event.preventDefault();
        setCommandOpen(true);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, []);

  const menuTreeItems: MenuProps['items'] = visibleGroupItems.map((group) => ({
    key: group.key,
    label: group.label,
    children: group.children.map((item) => ({ key: item.key, label: item.label, icon: item.icon })),
  }));

  const userMenuItems: MenuProps['items'] = [
    { key: 'profile', icon: <IdcardOutlined />, label: '个人信息' },
    { key: 'password', icon: <LockOutlined />, label: '修改密码' },
    { type: 'divider' as const },
    { key: 'logout', icon: <LogoutOutlined />, label: '退出登录' },
  ];

  const renderNavigationNode = (inlineCollapsed = false) => (
    <div className={`admin-nav ${inlineCollapsed ? 'admin-nav-collapsed' : ''}`}>
      {!inlineCollapsed ? (
        <div className="admin-menu-search">
          <Input.Search
            allowClear
            value={menuKeyword}
            placeholder="搜索菜单"
            onChange={(event) => setMenuKeyword(event.target.value)}
          />
        </div>
      ) : null}
      <div className="admin-nav-menu-scroll">
        <Menu
          mode="inline"
          inlineCollapsed={inlineCollapsed}
          selectedKeys={availablePageKeys.includes(activePage) ? [activePage] : []}
          openKeys={inlineCollapsed ? [] : openMenuGroups}
          items={menuTreeItems}
          onOpenChange={(keys) => setOpenMenuGroups(keys as string[])}
          onClick={(e) => {
            navigateToPage(e.key as PageKey, true);
          }}
        />
      </div>
    </div>
  );

  if (!session) return <LoginPage onLogin={setSession} />;

  return (
    <Layout className="admin-layout">
      {contextHolder}
      <div className="admin-decor" aria-hidden="true">
        <span className="admin-decor-orb admin-decor-orb-1" />
        <span className="admin-decor-orb admin-decor-orb-2" />
        <span className="admin-decor-grid" />
      </div>

      {!isMobile && (
        <Layout.Sider className={`admin-sider ${siderCollapsed ? 'is-collapsed' : ''}`} width={siderCollapsed ? 72 : 212}>
          <div className="admin-sider-inner">
            <div className="brand-block">
                <Typography.Title level={4}>OneCommunity</Typography.Title>
                <Typography.Text type="secondary">物业管理平台</Typography.Text>
            </div>
            {renderNavigationNode(siderCollapsed)}
          </div>
        </Layout.Sider>
      )}

      <Drawer title="OneCommunity" placement="left" width={252} className="admin-mobile-drawer" open={mobileNavOpen} onClose={() => setMobileNavOpen(false)}>
        {renderNavigationNode(false)}
      </Drawer>

      <Layout>
        <Layout.Header className="admin-header">
          <Space size={12} className="admin-header-left">
            {isMobile && (
              <Button type="text" icon={<MenuOutlined />} aria-label="打开导航菜单" onClick={() => setMobileNavOpen(true)} />
            )}
            <div className="admin-header-brand">
              <span className="admin-header-brand-dot" />
              <span className="admin-header-brand-meta">
                <Typography.Text className="admin-header-brand-name">{pageTitleMap[activePage]}</Typography.Text>
              </span>
            </div>
          </Space>
          <Space size={16} className="admin-header-user">
            {!isMobile ? (
              <Tooltip title="全局搜索（Ctrl/Cmd + K）">
                <Button
                  className="admin-header-icon-btn"
                  icon={<SearchOutlined />}
                  aria-label="打开全局搜索"
                  onClick={() => setCommandOpen(true)}
                />
              </Tooltip>
            ) : null}
            {!isMobile ? (
              <Tooltip title={siderCollapsed ? '展开侧边栏' : '收起侧边栏'}>
                <Button
                  className="admin-header-icon-btn"
                  icon={siderCollapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />}
                  aria-label={siderCollapsed ? '展开侧边栏' : '收起侧边栏'}
                  onClick={() => setSiderCollapsed((v) => !v)}
                />
              </Tooltip>
            ) : null}
            <Dropdown
              trigger={['click']}
              menu={{
                items: quickSwitchMenuItems,
                onClick: ({ key }) => navigateToPage(key as PageKey),
              }}
            >
              <Tooltip title="快速切换模块">
                <Button className="admin-header-icon-btn" icon={<CompassOutlined />} aria-label="快速切换模块" />
              </Tooltip>
            </Dropdown>
            <Dropdown
              trigger={['click']}
              menu={{
                selectable: true,
                selectedKeys: [themeMode],
                items: themeMenuItems,
                onClick: ({ key }) => onThemeModeChange(key as AdminThemeMode),
              }}
            >
              <Tooltip title="切换主题">
                <Button className="admin-header-icon-btn" icon={<BgColorsOutlined />} aria-label="切换主题" />
              </Tooltip>
            </Dropdown>
            <Dropdown
              trigger={['click']}
              menu={{
                selectable: true,
                selectedKeys: [densityMode],
                items: densityMenuItems,
                onClick: ({ key }) => setDensityMode(key as DensityMode),
              }}
            >
              <Tooltip title="切换页面密度">
                <Button className="admin-header-icon-btn" icon={<ColumnHeightOutlined />} aria-label="切换页面密度" />
              </Tooltip>
            </Dropdown>
            <Badge count={unreadCount} size="small" offset={[-2, 2]}>
              <Button className="admin-header-icon-btn" icon={<BellOutlined />} onClick={() => { void handleOpenReminder(); }} aria-label="打开消息提醒" />
            </Badge>
            <Dropdown
              menu={{
                items: userMenuItems,
                onClick: ({ key }) => {
                  if (key === 'profile') {
                    setProfileOpen(true);
                    void loadProfile();
                    return;
                  }
                  if (key === 'password') {
                    passwordForm.resetFields();
                    setPasswordOpen(true);
                    return;
                  }
                  if (key === 'logout') {
                    handleLogout();
                  }
                },
              }}
              trigger={['click']}
            >
              <Button className="admin-user-trigger">
                <Space size={10}>
                  <Avatar size={34} className="admin-user-avatar" icon={<UserOutlined />} />
                  <span className="admin-user-meta">
                    <Typography.Text className="admin-user-name">{session.name}</Typography.Text>
                    <Typography.Text type="secondary" className="admin-user-role">{roleLabel(session.role)}</Typography.Text>
                  </span>
                  <DownOutlined />
                </Space>
              </Button>
            </Dropdown>
          </Space>
        </Layout.Header>
        <Layout.Content className="admin-content">
          <div className={`content-shell theme-${activePage} density-${densityMode}`}>
            <Suspense
              fallback={
                <div className="page-loading" aria-live="polite">
                  <Spin size="large" />
                </div>
              }
            >
              {pageNode}
            </Suspense>
          </div>
        </Layout.Content>
      </Layout>

      <Drawer
        title="消息提醒"
        placement="right"
        width={380}
        open={reminderOpen}
        onClose={() => setReminderOpen(false)}
      >
        <List
          dataSource={reminders}
          locale={{ emptyText: '暂无提醒' }}
          renderItem={(item) => (
            <List.Item>
              <List.Item.Meta
                title={
                  <Space>
                    <Typography.Text strong>{item.title}</Typography.Text>
                  </Space>
                }
                description={
                  <Space direction="vertical" size={2}>
                    <Space>
                      {reminderTypeIcon(item.remindType)}
                      <Tag>{reminderTypeText(item.remindType)}</Tag>
                    </Space>
                    <Typography.Text>{item.contentText || '-'}</Typography.Text>
                    <Typography.Text type="secondary">{dayjs(item.createdAt).format('YYYY-MM-DD HH:mm:ss')}</Typography.Text>
                  </Space>
                }
              />
            </List.Item>
          )}
        />
      </Drawer>

      <Modal
        title="个人信息"
        open={profileOpen}
        onCancel={() => setProfileOpen(false)}
        footer={[
          <Button key="close" onClick={() => setProfileOpen(false)}>
            关闭
          </Button>,
        ]}
      >
        {profileLoading ? (
          <div className="page-loading" aria-live="polite">
            <Spin />
          </div>
        ) : (
          <Descriptions column={1} bordered size="small">
            <Descriptions.Item label="用户ID">{profile?.userId ?? session.userId}</Descriptions.Item>
            <Descriptions.Item label="姓名">{profile?.name ?? session.name}</Descriptions.Item>
            <Descriptions.Item label="角色">{roleLabel(profile?.role ?? session.role)}</Descriptions.Item>
            <Descriptions.Item label="手机号">{profile?.mobile || '-'}</Descriptions.Item>
            <Descriptions.Item label="最后登录">
              {profile?.lastLoginAt ? dayjs(profile.lastLoginAt).format('YYYY-MM-DD HH:mm:ss') : '-'}
            </Descriptions.Item>
          </Descriptions>
        )}
      </Modal>

      <Modal
        title="修改密码"
        open={passwordOpen}
        onCancel={() => {
          if (!passwordSaving) {
            setPasswordOpen(false);
            passwordForm.resetFields();
          }
        }}
        onOk={() => passwordForm.submit()}
        confirmLoading={passwordSaving}
        okText="确认修改"
      >
        <Form
          form={passwordForm}
          layout="vertical"
          onFinish={async (values) => {
            setPasswordSaving(true);
            try {
              await changeAdminPassword({
                userId: session.userId,
                oldPassword: values.oldPassword,
                newPassword: values.newPassword,
              });
              msgApi.success('密码修改成功，请重新登录');
              setPasswordOpen(false);
              passwordForm.resetFields();
              handleLogout();
            } catch (error) {
              msgApi.error((error as Error).message || '修改密码失败');
            } finally {
              setPasswordSaving(false);
            }
          }}
        >
          <Form.Item
            label="旧密码"
            name="oldPassword"
            rules={[{ required: true, message: '请输入旧密码' }]}
          >
            <Input.Password placeholder="请输入旧密码" />
          </Form.Item>
          <Form.Item
            label="新密码"
            name="newPassword"
            rules={[
              { required: true, message: '请输入新密码' },
              { min: 6, message: '新密码至少 6 位' },
            ]}
          >
            <Input.Password placeholder="请输入新密码（至少 6 位）" />
          </Form.Item>
          <Form.Item
            label="确认新密码"
            name="confirmPassword"
            dependencies={['newPassword']}
            rules={[
              { required: true, message: '请再次输入新密码' },
              ({ getFieldValue }) => ({
                validator(_, value) {
                  if (!value || getFieldValue('newPassword') === value) {
                    return Promise.resolve();
                  }
                  return Promise.reject(new Error('两次输入的新密码不一致'));
                },
              }),
            ]}
          >
            <Input.Password placeholder="请再次输入新密码" />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title="全局搜索"
        open={commandOpen}
        onCancel={() => {
          setCommandOpen(false);
          setCommandKeyword('');
        }}
        footer={null}
        width={560}
        destroyOnClose
      >
        <Space direction="vertical" style={{ width: '100%' }} size={10}>
          <Input
            autoFocus
            allowClear
            placeholder="输入模块或操作名称（例如：工单、公告、密码）"
            prefix={<SearchOutlined />}
            value={commandKeyword}
            onChange={(event) => setCommandKeyword(event.target.value)}
            onPressEnter={() => {
              const firstLocal = filteredCommandActions[0];
              if (firstLocal) {
                firstLocal.run();
                setCommandOpen(false);
                setCommandKeyword('');
                return;
              }
              const firstRemote = remoteSearchItems[0];
              if (firstRemote) {
                openTargetBySearch(firstRemote);
                setCommandOpen(false);
                setCommandKeyword('');
              }
            }}
          />
          <div className="admin-command-list">
            <Typography.Text type="secondary">本地命令</Typography.Text>
            <List
              size="small"
              dataSource={filteredCommandActions}
              locale={{ emptyText: '未找到匹配命令' }}
              renderItem={(item) => (
                <List.Item
                  className="admin-command-item"
                  onClick={() => {
                    item.run();
                    setCommandOpen(false);
                    setCommandKeyword('');
                  }}
                >
                  <Space style={{ width: '100%', justifyContent: 'space-between' }}>
                    <Typography.Text>{item.label}</Typography.Text>
                    <Tag>{item.hint}</Tag>
                  </Space>
                </List.Item>
              )}
            />
            <Typography.Text type="secondary">实体搜索</Typography.Text>
            <List
              size="small"
              loading={remoteSearchLoading}
              dataSource={remoteSearchItems}
              locale={{ emptyText: commandKeyword.trim().length < 2 ? '输入至少2个字可搜索工单/车辆/合同/业主/员工' : '未命中实体' }}
              renderItem={(item) => (
                <List.Item
                  className="admin-command-item"
                  onClick={() => {
                    openTargetBySearch(item);
                    setCommandOpen(false);
                    setCommandKeyword('');
                  }}
                >
                  <Space style={{ width: '100%', justifyContent: 'space-between' }}>
                    <Space direction="vertical" size={0}>
                      <Typography.Text>{item.title}</Typography.Text>
                      <Typography.Text type="secondary" style={{ fontSize: 12 }}>{item.subtitle || '-'}</Typography.Text>
                    </Space>
                    <Tag>{item.type}</Tag>
                  </Space>
                </List.Item>
              )}
            />
          </div>
        </Space>
      </Modal>
    </Layout>
  );
}
