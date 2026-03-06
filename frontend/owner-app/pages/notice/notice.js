const { fetchOwnerNotices } = require('../../services/notice');
const { ensureLogin } = require('../../utils/auth-guard');

Page({
  data: {
    notices: []
  },

  onShow() {
    if (!ensureLogin()) return;
    this.loadData();
  },

  async loadData() {
    try {
      const notices = await fetchOwnerNotices();
      this.setData({ notices });
    } catch (error) {
      this.setData({ notices: [] });
      wx.showToast({ title: error.message || '\u52a0\u8f7d\u5931\u8d25', icon: 'none' });
    }
  },

  goDetail(e) {
    const { id } = e.currentTarget.dataset;
    wx.navigateTo({ url: `/pages/notice-detail/notice-detail?id=${id}` });
  }
});