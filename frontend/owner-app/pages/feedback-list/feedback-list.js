const { ensureLogin } = require('../../utils/auth-guard');
const { listFeedback } = require('../../services/feedback');

Page({
  data: {
    status: '',
    loading: false,
    list: [],
    tabs: [
      { label: '\u5168\u90e8', value: '' },
      { label: '\u5f85\u53d7\u7406', value: 'PENDING' },
      { label: '\u5904\u7406\u4e2d', value: 'PROCESSING' },
      { label: '\u5df2\u56de\u590d', value: 'REPLIED' },
      { label: '\u5df2\u5173\u95ed', value: 'CLOSED' }
    ]
  },

  onShow() {
    if (!ensureLogin()) return;
    this.loadList();
  },

  async loadList() {
    this.setData({ loading: true });
    try {
      const list = await listFeedback(this.data.status);
      this.setData({ list: list || [] });
    } catch (error) {
      wx.showToast({ title: error.message || '\u52a0\u8f7d\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ loading: false });
    }
  },

  onSwitchTab(e) {
    const { status } = e.currentTarget.dataset;
    this.setData({ status: status || '' });
    this.loadList();
  },

  onCreate() {
    wx.navigateTo({ url: '/pages/feedback-submit/feedback-submit' });
  },

  onOpenDetail(e) {
    const { id } = e.currentTarget.dataset;
    wx.navigateTo({ url: `/pages/feedback-detail/feedback-detail?id=${id}` });
  }
});