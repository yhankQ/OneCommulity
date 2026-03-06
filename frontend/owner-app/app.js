const { readSession, saveSession, clearSession } = require('./utils/storage');

App({
  globalData: {
    apiBase: 'http://10.10.1.46:8080/api',
    session: null,
    profile: {
      name: '\u4e1a\u4e3b\u7528\u6237',
      building: '-',
      phone: '-'
    }
  },

  onLaunch() {
    const session = readSession();
    if (session?.token) {
      this.setSession(session);
    }
  },

  setSession(session) {
    const parsedUserId = Number(session.userId || session.id || 0);
    const expiresIn = Number(session.expiresIn || 0);
    const normalized = {
      token: session.token || '',
      refreshToken: session.refreshToken || '',
      expiresAt: session.expiresAt || (expiresIn > 0 ? Date.now() + expiresIn * 1000 : null),
      userId: Number.isFinite(parsedUserId) ? parsedUserId : 0,
      name: session.name || '\u4e1a\u4e3b\u7528\u6237',
      building: session.building || '-',
      phone: session.phone || '-'
    };

    this.globalData.session = normalized;
    this.globalData.profile = {
      name: normalized.name,
      building: normalized.building,
      phone: normalized.phone
    };
    saveSession(normalized);
  },

  clearSession() {
    this.globalData.session = null;
    clearSession();
  }
});
