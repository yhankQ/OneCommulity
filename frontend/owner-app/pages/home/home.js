const { fetchOwnerNotices } = require('../../services/notice');
const { ensureLogin } = require('../../utils/auth-guard');

Page({
  data: {
    notices: [],
    loading: false
  },

  onShow() {
    if (!ensureLogin()) return;
    this.loadPageData();
  },

  async loadPageData() {
    this.setData({ loading: true });
    try {
      const notices = await fetchOwnerNotices();
      this.setData({ notices: (notices || []).slice(0, 2), loading: false });
    } catch (error) {
      this.setData({ notices: [], loading: false });
      wx.showToast({ title: error.message || '\u52a0\u8f7d\u5931\u8d25', icon: 'none' });
    }
  },

  goSubmit() {
    wx.navigateTo({ url: '/pages/workorder-submit/workorder-submit' });
  },

  goOrders() {
    wx.switchTab({ url: '/pages/workorder-list/workorder-list' });
  },

  goFeedback() {
    wx.navigateTo({ url: '/pages/feedback-list/feedback-list' });
  },

  goNotices() {
    wx.navigateTo({ url: '/pages/notice/notice' });
  },

  goNoticeDetail(e) {
    const { id } = e.currentTarget.dataset;
    wx.navigateTo({ url: `/pages/notice-detail/notice-detail?id=${id}` });
  }
});