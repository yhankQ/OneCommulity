const { passwordLogin } = require('../../services/auth');

Page({
  data: {
    mobile: '',
    password: '',
    loading: false
  },

  onLoad() {
    const app = getApp();
    if (app.globalData.session?.token) {
      wx.switchTab({ url: '/pages/home/home' });
    }
  },

  onMobileChange(e) {
    this.setData({ mobile: String(e.detail.value || '').trim() });
  },

  onPasswordChange(e) {
    this.setData({ password: String(e.detail.value || '').trim() });
  },

  async onLogin() {
    const { mobile, password } = this.data;
    if (!mobile || !password) {
      wx.showToast({ title: '\u8bf7\u8f93\u5165\u624b\u673a\u53f7\u548c\u5bc6\u7801', icon: 'none' });
      return;
    }

    this.setData({ loading: true });
    try {
      const data = await passwordLogin(mobile, password);
      const role = data.role || 'STAFF';
      if (role === 'OWNER') {
        throw new Error('\u8be5\u8d26\u53f7\u4e0d\u662f\u5458\u5de5\u8d26\u53f7');
      }
      getApp().setSession(data);
      wx.showToast({ title: '\u767b\u5f55\u6210\u529f', icon: 'success' });
      setTimeout(() => wx.switchTab({ url: '/pages/home/home' }), 250);
    } catch (error) {
      wx.showToast({ title: error.message || '\u767b\u5f55\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ loading: false });
    }
  }
});