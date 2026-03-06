const { ensureLogin } = require('../../utils/auth-guard');
const { listReminders } = require('../../services/profile');
const { formatRoleText } = require('../../utils/role');

function setMineTabUnread(hasUnread) {
  wx.setTabBarItem({
    index: 3,
    text: hasUnread ? '\u6211\u7684\u25CF' : '\u6211\u7684'
  });
}

Page({
  data: {
    profile: { name: '-', role: 'STAFF', mobile: '-' },
    roleText: '\u7269\u4e1a\u5458\u5de5',
    unreadCount: 0
  },

  async onShow() {
    if (!ensureLogin()) return;
    const app = getApp();
    if (typeof app.refreshProfile === 'function') {
      await app.refreshProfile();
    }
    const profile = app.globalData.profile || this.data.profile;
    this.setData({ profile, roleText: formatRoleText(profile.role) });
    await this.loadUnread();
  },

  async loadUnread() {
    try {
      const reminderPage = await listReminders();
      const reminders = reminderPage?.content || reminderPage || [];
      const unreadCount = Array.isArray(reminders) ? reminders.length : 0;
      this.setData({ unreadCount });
      setMineTabUnread(unreadCount > 0);
    } catch (error) {
      this.setData({ unreadCount: 0 });
      setMineTabUnread(false);
    }
  },

  goInspection() { wx.navigateTo({ url: '/pages/inspection/inspection' }); },
  goLeave() { wx.navigateTo({ url: '/pages/leave-apply/leave-apply' }); },
  goMessages() { wx.navigateTo({ url: '/pages/notice/notice?mode=message' }); },
  goChangePassword() { wx.navigateTo({ url: '/pages/change-password/change-password' }); },

  logout() {
    const app = getApp();
    app.clearSession();
    setMineTabUnread(false);
    wx.showToast({ title: '\u5df2\u9000\u51fa\u767b\u5f55', icon: 'success' });
    setTimeout(() => wx.reLaunch({ url: '/pages/login/login' }), 250);
  }
});
