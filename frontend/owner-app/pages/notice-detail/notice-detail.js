const { fetchNoticeDetail } = require('../../services/notice');
const { ensureLogin } = require('../../utils/auth-guard');

Page({
  data: {
    detail: null,
    loading: true
  },

  async onLoad(options) {
    if (!ensureLogin()) {
      this.setData({ loading: false });
      return;
    }

    const { id } = options;
    if (!id) {
      this.setData({ loading: false });
      return;
    }

    try {
      const detail = await fetchNoticeDetail(id);
      this.setData({ detail, loading: false });
    } catch (error) {
      this.setData({ detail: null, loading: false });
      wx.showToast({ title: error.message || '\u52a0\u8f7d\u5931\u8d25', icon: 'none' });
    }
  }
});