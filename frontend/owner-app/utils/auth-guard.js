function ensureLogin() {
  const app = getApp();
  const token = app.globalData.session?.token;
  if (token) {
    return true;
  }

  const pages = getCurrentPages();
  const currentRoute = pages[pages.length - 1]?.route || '';
  if (currentRoute !== 'pages/login/login') {
    wx.navigateTo({ url: '/pages/login/login' });
  }
  return false;
}

module.exports = { ensureLogin };
