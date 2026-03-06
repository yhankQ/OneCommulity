const { ensureLogin } = require('../../utils/auth-guard');
const { changePassword } = require('../../services/auth');

function currentUserId() {
  const app = getApp();
  return Number(app.globalData.session?.userId || 0);
}

Page({
  data: {
    submitting: false,
    oldPassword: '',
    newPassword: '',
    confirmPassword: ''
  },

  onShow() {
    ensureLogin();
  },

  onInput(e) {
    const field = e.currentTarget.dataset.field;
    const value = String(e.detail.value || '');
    this.setData({ [field]: value });
  },

  async onSubmit() {
    if (this.data.submitting) return;
    const userId = currentUserId();
    const oldPassword = String(this.data.oldPassword || '').trim();
    const newPassword = String(this.data.newPassword || '').trim();
    const confirmPassword = String(this.data.confirmPassword || '').trim();

    if (!userId) {
      wx.showToast({ title: '\u767b\u5f55\u72b6\u6001\u5df2\u5931\u6548', icon: 'none' });
      return;
    }
    if (!oldPassword) {
      wx.showToast({ title: '\u8bf7\u8f93\u5165\u65e7\u5bc6\u7801', icon: 'none' });
      return;
    }
    if (!newPassword || newPassword.length < 6) {
      wx.showToast({ title: '\u65b0\u5bc6\u7801\u81f3\u5c11 6 \u4f4d', icon: 'none' });
      return;
    }
    if (newPassword !== confirmPassword) {
      wx.showToast({ title: '\u4e24\u6b21\u8f93\u5165\u7684\u65b0\u5bc6\u7801\u4e0d\u4e00\u81f4', icon: 'none' });
      return;
    }
    if (oldPassword === newPassword) {
      wx.showToast({ title: '\u65b0\u5bc6\u7801\u4e0d\u80fd\u4e0e\u65e7\u5bc6\u7801\u76f8\u540c', icon: 'none' });
      return;
    }

    this.setData({ submitting: true });
    try {
      await changePassword(userId, oldPassword, newPassword);
      wx.showToast({ title: '\u5bc6\u7801\u4fee\u6539\u6210\u529f', icon: 'success' });
      setTimeout(() => wx.navigateBack(), 300);
    } catch (error) {
      wx.showToast({ title: error.message || '\u4fee\u6539\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ submitting: false });
    }
  }
});