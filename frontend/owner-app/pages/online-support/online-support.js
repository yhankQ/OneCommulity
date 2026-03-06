const { ensureLogin } = require('../../utils/auth-guard');
const { fetchSupportNotifications } = require('../../services/support');

const SUPPORT_ACTIONS = [
  {
    title: '\u63d0\u4ea4\u62a5\u4fee\u5de5\u5355',
    description: '\u8bbe\u5907\u6545\u969c\u3001\u516c\u5171\u533a\u57df\u7ef4\u4fee\u3001\u5e94\u6025\u5904\u7406',
    action: 'navigate',
    path: '/pages/workorder-submit/workorder-submit',
    tone: 'workorder'
  },
  {
    title: '\u6295\u8bc9\u4e0e\u5efa\u8bae',
    description: '\u63d0\u4ea4\u6295\u8bc9\u3001\u5efa\u8bae\u3001\u8868\u626c\u6216\u4e3e\u62a5',
    action: 'navigate',
    path: '/pages/feedback-list/feedback-list',
    tone: 'feedback'
  },
  {
    title: '\u5ba2\u670d\u70ed\u7ebf',
    description: '7x12 \u4eba\u5de5\u670d\u52a1\uff0c\u7d27\u6025\u95ee\u9898\u53ef\u76f4\u63a5\u62e8\u6253',
    action: 'phone',
    phone: '4008001234',
    tone: 'phone'
  }
];

function parseUnread(value) {
  const unread = Number(value);
  return Number.isFinite(unread) ? unread : 0;
}

Page({
  data: {
    loading: false,
    actions: SUPPORT_ACTIONS,
    notifications: [],
    unreadTotal: 0
  },

  onShow() {
    if (!ensureLogin()) return;
    this.loadNotifications();
  },

  onPullDownRefresh() {
    this.loadNotifications().finally(() => wx.stopPullDownRefresh());
  },

  async loadNotifications() {
    this.setData({ loading: true });
    try {
      const rows = await fetchSupportNotifications();
      const notifications = (rows || []).map((item) => ({
        sessionId: item.sessionId,
        workOrderId: item.workOrderId,
        unreadCount: parseUnread(item.unreadCount),
        sessionStatus: item.sessionStatus || 'ACTIVE'
      }));
      const unreadTotal = notifications.reduce((sum, item) => sum + item.unreadCount, 0);
      this.setData({ notifications, unreadTotal });
    } catch (error) {
      wx.showToast({ title: error.message || '\u52a0\u8f7d\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ loading: false });
    }
  },

  onActionTap(e) {
    const { action, path, phone } = e.currentTarget.dataset;
    if (action === 'navigate' && path) {
      wx.navigateTo({ url: path });
      return;
    }
    if (action === 'phone' && phone) {
      wx.makePhoneCall({ phoneNumber: phone });
      return;
    }
    wx.showToast({ title: '\u6682\u4e0d\u652f\u6301\u8be5\u64cd\u4f5c', icon: 'none' });
  },

  onOpenWorkOrder(e) {
    const { id } = e.currentTarget.dataset;
    if (!id) return;
    wx.navigateTo({ url: `/pages/workorder-detail/workorder-detail?id=${id}` });
  }
});