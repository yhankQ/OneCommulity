const { readSession, saveSession, clearSession } = require('./utils/storage');
const { fetchMe } = require('./services/auth');

App({
  globalData: {
    apiBase: 'http://10.10.1.46:8080/api',
    session: null,
    profile: {
      name: '\u5458\u5de5\u7528\u6237',
      role: 'STAFF',
      mobile: '-',
    },
  },

  async onLaunch() {
    const session = readSession();
    if (!session?.token) return;

    this.setSession(session);

    await this.refreshProfile();
  },

  async refreshProfile() {
    const session = this.globalData.session;
    const userId = Number(session?.userId || session?.id || 0);
    if (!session?.token || !userId) return null;
    try {
      const me = await fetchMe(userId);
      if (me && (me.name || me.role || me.mobile)) {
        this.setSession({
          ...session,
          name: me.name || session.name,
          role: me.role || session.role,
          mobile: me.mobile || session.mobile,
        });
        return me;
      }
    } catch (error) {
      // keep local session when profile refresh fails
    }
    return null;
  },

  setSession(session) {
    const parsedUserId = Number(session.userId || session.id || 0);
    const expiresIn = Number(session.expiresIn || 0);
    const normalized = {
      token: session.token || '',
      refreshToken: session.refreshToken || '',
      expiresAt: session.expiresAt || (expiresIn > 0 ? Date.now() + expiresIn * 1000 : null),
      userId: Number.isFinite(parsedUserId) ? parsedUserId : 0,
      name: session.name || '\u5458\u5de5\u7528\u6237',
      role: session.role || 'STAFF',
      mobile: session.mobile || '-',
    };
    this.globalData.session = normalized;
    this.globalData.profile = {
      name: normalized.name,
      role: normalized.role,
      mobile: normalized.mobile,
    };
    saveSession(normalized);
  },

  clearSession() {
    this.globalData.session = null;
    clearSession();
  },
});
