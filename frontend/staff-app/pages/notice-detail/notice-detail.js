const { ensureLogin } = require('../../utils/auth-guard');
const { listNotices } = require('../../services/notice');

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

function normalizeDetail(item) {
  return {
    ...item,
    title: item.title || item.messageTitle || '\u6d88\u606f\u8be6\u60c5',
    displayTime: formatDateTime(item.createdAt || item.publishTime || item.updatedAt),
    contentRich: item.contentRich || item.contentText || item.messageText || item.summary || ''
  };
}

Page({
  data: { id: null, mode: 'notice', detail: {} },

  onLoad(options) {
    this.setData({
      id: Number(options.id) || null,
      mode: options.mode === 'message' ? 'message' : 'notice'
    });
  },

  async onShow() {
    if (!ensureLogin()) return;

    if (this.data.mode === 'message') {
      const app = getApp();
      const detail = normalizeDetail(app.globalData.noticeDetailCache || {});
      this.setData({ detail });
      return;
    }

    try {
      const data = await listNotices();
      const list = data?.content || data || [];
      const row = list.find((item) => Number(item.id) === this.data.id) || {};
      this.setData({ detail: normalizeDetail(row) });
    } catch (error) {
      wx.showToast({ title: error.message || '\u52a0\u8f7d\u5931\u8d25', icon: 'none' });
    }
  }
});