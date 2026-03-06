const { ensureLogin } = require('../../utils/auth-guard');
const { listNotices } = require('../../services/notice');
const { listReminders, markReminderRead } = require('../../services/profile');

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

function normalizeItemTime(item) {
  const raw = item.createdAt || item.publishTime || item.updatedAt;
  return {
    ...item,
    displayTime: formatDateTime(raw)
  };
}

function setMineTabUnread(hasUnread) {
  wx.setTabBarItem({
    index: 3,
    text: hasUnread ? '\u6211\u7684\u25CF' : '\u6211\u7684'
  });
}

Page({
  data: {
    mode: 'notice',
    title: '\u516c\u544a\u5217\u8868',
    items: []
  },

  onLoad(query) {
    const mode = query?.mode === 'message' ? 'message' : 'notice';
    const title = mode === 'message' ? '\u6d88\u606f\u901a\u77e5' : '\u516c\u544a\u5217\u8868';
    this.setData({ mode, title });
    wx.setNavigationBarTitle({ title });
  },

  async onShow() {
    if (!ensureLogin()) return;
    try {
      if (this.data.mode === 'message') {
        const reminderPage = await listReminders();
        const items = (reminderPage?.content || reminderPage || []).map(normalizeItemTime);
        this.setData({ items });
        setMineTabUnread(items.length > 0);
      } else {
        const noticePage = await listNotices();
        const items = (noticePage?.content || noticePage || []).map(normalizeItemTime);
        this.setData({ items });
      }
    } catch (error) {
      wx.showToast({ title: error.message || '\u52a0\u8f7d\u5931\u8d25', icon: 'none' });
    }
  },

  async goDetail(e) {
    const { id, index } = e.currentTarget.dataset;
    const item = this.data.items[Number(index)] || {};

    if (this.data.mode === 'notice' && id) {
      wx.navigateTo({ url: `/pages/notice-detail/notice-detail?id=${id}` });
      return;
    }

    if (this.data.mode === 'message' && item.id) {
      try {
        await markReminderRead([item.id]);
        const nextItems = this.data.items.filter((_, idx) => idx !== Number(index));
        this.setData({ items: nextItems });
        setMineTabUnread(nextItems.length > 0);
      } catch (error) {
        wx.showToast({ title: error.message || '\u6807\u8bb0\u5df2\u8bfb\u5931\u8d25', icon: 'none' });
      }
    }

    const app = getApp();
    app.globalData.noticeDetailCache = item;
    wx.navigateTo({ url: '/pages/notice-detail/notice-detail?mode=message' });
  }
});