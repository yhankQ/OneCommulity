const { ensureLogin } = require('../../utils/auth-guard');
const { detailFeedback, urgeFeedback, commentFeedback, evaluateFeedback } = require('../../services/feedback');

Page({
  data: {
    id: null,
    detail: null,
    commentText: '',
    evaluateStar: 5,
    evaluateText: '',
    loading: false
  },

  onLoad(query) {
    if (!ensureLogin()) return;
    this.setData({ id: query.id || null });
    this.loadDetail();
  },

  async loadDetail() {
    if (!this.data.id) return;
    this.setData({ loading: true });
    try {
      const detail = await detailFeedback(this.data.id);
      this.setData({ detail });
    } catch (error) {
      wx.showToast({ title: error.message || '\u52a0\u8f7d\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ loading: false });
    }
  },

  async onUrge() {
    try {
      await urgeFeedback(this.data.id);
      wx.showToast({ title: '\u5df2\u50ac\u529e', icon: 'success' });
      this.loadDetail();
    } catch (error) {
      wx.showToast({ title: error.message || '\u50ac\u529e\u5931\u8d25', icon: 'none' });
    }
  },

  onCommentInput(e) {
    this.setData({ commentText: e.detail.value });
  },

  async onCommentSubmit() {
    if (!this.data.commentText.trim()) {
      wx.showToast({ title: '\u8bf7\u8f93\u5165\u8865\u5145\u8bf4\u660e', icon: 'none' });
      return;
    }
    try {
      await commentFeedback(this.data.id, this.data.commentText.trim());
      wx.showToast({ title: '\u5df2\u8ffd\u52a0', icon: 'success' });
      this.setData({ commentText: '' });
      this.loadDetail();
    } catch (error) {
      wx.showToast({ title: error.message || '\u63d0\u4ea4\u5931\u8d25', icon: 'none' });
    }
  },

  onStarChange(e) {
    const index = Number(e.detail.value || 0);
    this.setData({ evaluateStar: index + 1 });
  },

  onEvaluateInput(e) {
    this.setData({ evaluateText: e.detail.value });
  },

  async onEvaluateSubmit() {
    try {
      await evaluateFeedback(this.data.id, this.data.evaluateStar, this.data.evaluateText);
      wx.showToast({ title: '\u8bc4\u4ef7\u6210\u529f', icon: 'success' });
      this.loadDetail();
    } catch (error) {
      wx.showToast({ title: error.message || '\u8bc4\u4ef7\u5931\u8d25', icon: 'none' });
    }
  }
});