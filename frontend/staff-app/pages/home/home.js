const { ensureLogin } = require('../../utils/auth-guard');
const { dashboardSummary } = require('../../services/workorder');
const { listVehicleAlerts } = require('../../services/vehicle');
const { listNotices } = require('../../services/notice');
const { listReminders } = require('../../services/profile');
const { formatRoleText } = require('../../utils/role');

function pad2(value) {
  return String(value).padStart(2, '0');
}

function formatDateTime(value) {
  if (!value) return '-';
  const date = new Date(String(value).replace(' ', 'T'));
  if (Number.isNaN(date.getTime())) {
    return String(value).replace('T', ' ').slice(0, 19);
  }
  const y = date.getFullYear();
  const m = pad2(date.getMonth() + 1);
  const d = pad2(date.getDate());
  const h = pad2(date.getHours());
  const mm = pad2(date.getMinutes());
  const s = pad2(date.getSeconds());
  return `${y}-${m}-${d} ${h}:${mm}:${s}`;
}

function normalizeNotice(item) {
  return {
    ...item,
    displayTime: formatDateTime(item.publishTime || item.createdAt || item.updatedAt)
  };
}

function setMineTabUnread(hasUnread) {
  wx.setTabBarItem({
    index: 3,
    text: hasUnread ? '\u6211\u7684\u25CF' : '\u6211\u7684'
  });
}

function getGreeting() {
  const hour = new Date().getHours();
  if (hour < 12) return '\u65e9\u4e0a\u597d';
  if (hour < 18) return '\u4e0b\u5348\u597d';
  return '\u665a\u4e0a\u597d';
}

Page({
  data: {
    greeting: getGreeting(),
    profile: { name: '\u5458\u5de5', role: 'STAFF', mobile: '-' },
    roleText: '\u7269\u4e1a\u5458\u5de5',
    summary: {},
    notices: [],
    openAlertCount: 0,
    todoCount: 0
  },

  async onShow() {
    if (!ensureLogin()) return;
    const app = getApp();
    if (typeof app.refreshProfile === 'function') {
      await app.refreshProfile();
    }
    const profile = app.globalData.profile || this.data.profile;
    this.setData({ profile, roleText: formatRoleText(profile.role) });
    await this.loadData();
  },

  async loadData() {
    try {
      const [summary, alerts, noticePage, reminderPage] = await Promise.all([
        dashboardSummary(),
        listVehicleAlerts(0, 10),
        listNotices(),
        listReminders()
      ]);
      const notices = (noticePage?.content || noticePage || []).map(normalizeNotice);
      const reminders = reminderPage?.content || reminderPage || [];
      const unreadCount = Array.isArray(reminders) ? reminders.length : 0;
      const openAlertCount = (alerts?.content || alerts || []).length;
      const todoCount = Number(summary?.pendingCount || 0) + openAlertCount;

      this.setData({
        summary: summary || {},
        notices: notices.slice(0, 4),
        openAlertCount,
        todoCount
      });

      setMineTabUnread(unreadCount > 0);
    } catch (error) {
      wx.showToast({ title: error.message || '\u52a0\u8f7d\u5931\u8d25', icon: 'none' });
    }
  },

  goWorkOrders() { wx.switchTab({ url: '/pages/workorder-list/workorder-list' }); },
  openWorkOrdersByStatus(status) {
    if (status) {
      wx.setStorageSync('staff_workorder_status', status);
    } else {
      wx.removeStorageSync('staff_workorder_status');
    }
    wx.switchTab({ url: '/pages/workorder-list/workorder-list' });
  },
  goPendingOrders() { this.openWorkOrdersByStatus('PENDING'); },
  goInProgressOrders() { this.openWorkOrdersByStatus('IN_PROGRESS'); },
  goCompletedOrders() { this.openWorkOrdersByStatus('COMPLETED'); },
  goVehicles() { wx.switchTab({ url: '/pages/vehicle-review/vehicle-review' }); },
  goInspection() { wx.navigateTo({ url: '/pages/inspection/inspection' }); },
  goLeave() { wx.navigateTo({ url: '/pages/leave-apply/leave-apply' }); },
  goNoticeList() { wx.navigateTo({ url: '/pages/notice/notice?mode=notice' }); },
  goNoticeDetail(e) {
    const { id } = e.currentTarget.dataset;
    if (!id) return;
    wx.navigateTo({ url: `/pages/notice-detail/notice-detail?id=${id}` });
  }
});
