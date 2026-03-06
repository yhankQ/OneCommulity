const { wechatLoginByCode, bindMobileAndLogin } = require('../../services/auth');

Page({
  data: {
    loading: false,
    bindRequired: false,
    wechatOpenId: '',
    mobile: '',
    phoneOptions: [],
    selectedPhoneIndex: 0
  },

  onLoad() {
    const options = wx.getStorageSync('owner_bind_mobile_history') || [];
    this.setData({
      phoneOptions: Array.isArray(options) ? options.filter((x) => typeof x === 'string' && x) : []
    });
  },

  async wechatAuthorizeLogin() {
    if (this.data.loading) return;
    this.setData({ loading: true });

    try {
      const loginResult = await new Promise((resolve, reject) => {
        wx.login({
          success: resolve,
          fail: () => reject(new Error('\u83b7\u53d6\u5fae\u4fe1\u6388\u6743\u7801\u5931\u8d25'))
        });
      });

      if (!loginResult.code) {
        throw new Error('\u5fae\u4fe1\u6388\u6743\u7801\u4e3a\u7a7a');
      }

      const result = await wechatLoginByCode(loginResult.code);
      if (result.bindRequired) {
        this.setData({
          bindRequired: true,
          wechatOpenId: result.wechatOpenId || '',
          mobile: ''
        });
        wx.showToast({ title: '\u5fae\u4fe1\u6388\u6743\u6210\u529f\uff0c\u8bf7\u9009\u62e9\u624b\u673a\u53f7\u7ed1\u5b9a', icon: 'none' });
      } else {
        this.finishLogin(result);
      }
    } catch (error) {
      wx.showToast({ title: error.message || '\u767b\u5f55\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ loading: false });
    }
  },

  onMobileInput(e) {
    this.setData({ mobile: String(e.detail.value || '').trim() });
  },

  onPhonePickChange(e) {
    const index = Number(e.detail.value || 0);
    this.setData({ selectedPhoneIndex: Number.isFinite(index) ? index : 0 });
  },

  useSelectedPhone() {
    const { phoneOptions, selectedPhoneIndex } = this.data;
    const mobile = phoneOptions[selectedPhoneIndex] || '';
    if (!mobile) {
      wx.showToast({ title: '\u8bf7\u5148\u9009\u62e9\u624b\u673a\u53f7', icon: 'none' });
      return;
    }
    this.setData({ mobile });
  },

  rememberMobile(mobile) {
    if (!mobile) return;
    const old = wx.getStorageSync('owner_bind_mobile_history') || [];
    const list = [mobile, ...(Array.isArray(old) ? old : []).filter((x) => x !== mobile)].slice(0, 5);
    wx.setStorageSync('owner_bind_mobile_history', list);
    this.setData({ phoneOptions: list, selectedPhoneIndex: 0 });
  },

  async bindMobile() {
    const { mobile, wechatOpenId, loading } = this.data;
    if (loading) return;

    if (!mobile) {
      wx.showToast({ title: '\u8bf7\u8f93\u5165\u624b\u673a\u53f7', icon: 'none' });
      return;
    }
    if (!/^1\d{10}$/.test(mobile)) {
      wx.showToast({ title: '\u624b\u673a\u53f7\u683c\u5f0f\u4e0d\u6b63\u786e', icon: 'none' });
      return;
    }

    this.setData({ loading: true });
    try {
      const result = await bindMobileAndLogin({
        wechatOpenId,
        mobile
      });
      this.rememberMobile(mobile);
      this.finishLogin(result);
    } catch (error) {
      wx.showToast({ title: error.message || '\u7ed1\u5b9a\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ loading: false });
    }
  },

  finishLogin(payload) {
    const app = getApp();
    const expiresAt = payload.expiresIn ? Date.now() + Number(payload.expiresIn) * 1000 : null;
    const session = {
      token: payload.token,
      refreshToken: payload.refreshToken || '',
      expiresAt,
      userId: payload.userId,
      name: payload.name || '\u4e1a\u4e3b\u7528\u6237',
      building: payload.building || '-',
      phone: payload.phone || ''
    };
    app.setSession(session);
    wx.showToast({ title: '\u767b\u5f55\u6210\u529f', icon: 'success' });
    setTimeout(() => {
      wx.reLaunch({ url: '/pages/home/home' });
    }, 500);
  }
});
