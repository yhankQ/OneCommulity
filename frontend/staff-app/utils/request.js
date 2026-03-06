let refreshingPromise = null;

function parseApiPayload(payload) {
  if (!payload || typeof payload !== 'object') {
    return payload;
  }
  if (Object.prototype.hasOwnProperty.call(payload, 'success')) {
    if (!payload.success) {
      throw new Error(payload.message || '\u8bf7\u6c42\u5931\u8d25');
    }
    return Object.prototype.hasOwnProperty.call(payload, 'data') ? payload.data : payload;
  }
  if (Object.prototype.hasOwnProperty.call(payload, 'code')) {
    const ok = Number(payload.code) === 0 || Number(payload.code) === 200;
    if (!ok) {
      throw new Error(payload.message || payload.msg || '\u8bf7\u6c42\u5931\u8d25');
    }
    return Object.prototype.hasOwnProperty.call(payload, 'data') ? payload.data : payload;
  }
  return payload;
}

function nativeRequest({ url, method = 'GET', data, header }) {
  const app = getApp();
  return new Promise((resolve, reject) => {
    wx.request({
      url: `${app.globalData.apiBase}${url}`,
      method,
      data,
      header,
      success: (res) => {
        if (res.statusCode >= 200 && res.statusCode < 300) {
          try {
            resolve(parseApiPayload(res.data));
          } catch (error) {
            reject(error);
          }
          return;
        }
        reject({ statusCode: res.statusCode, data: res.data });
      },
      fail: () => reject(new Error('\u7f51\u7edc\u5f02\u5e38\uff0c\u8bf7\u7a0d\u540e\u91cd\u8bd5'))
    });
  });
}

function redirectToLoginIfNeeded() {
  const pages = getCurrentPages();
  const currentRoute = pages[pages.length - 1]?.route || '';
  if (currentRoute !== 'pages/login/login') {
    wx.reLaunch({ url: '/pages/login/login' });
  }
}

async function refreshSessionToken() {
  if (refreshingPromise) {
    return refreshingPromise;
  }
  const app = getApp();
  const oldSession = app.globalData.session;
  if (!oldSession?.refreshToken) {
    return false;
  }

  refreshingPromise = (async () => {
    try {
      const payload = await nativeRequest({
        url: '/admin/auth/refresh',
        method: 'POST',
        data: { refreshToken: oldSession.refreshToken }
      });
      if (!payload?.token) {
        return false;
      }
      app.setSession({
        ...oldSession,
        token: payload.token,
        refreshToken: payload.refreshToken || oldSession.refreshToken,
        expiresAt: payload.expiresIn ? Date.now() + Number(payload.expiresIn) * 1000 : oldSession.expiresAt
      });
      return true;
    } catch (e) {
      return false;
    } finally {
      refreshingPromise = null;
    }
  })();

  return refreshingPromise;
}

async function request({ url, method = 'GET', data, auth = true, retry = true, headers = {} }) {
  const app = getApp();
  const token = app.globalData.session?.token;
  const role = app.globalData.session?.role;
  const header = {
    ...headers,
    ...(auth && token ? { Authorization: `Bearer ${token}` } : {}),
    ...(auth && role ? { 'X-Operator-Role': String(role).toUpperCase() } : {})
  };

  try {
    return await nativeRequest({ url, method, data, header });
  } catch (error) {
    if (auth && retry && Number(error?.statusCode) === 401) {
      const refreshed = await refreshSessionToken();
      if (refreshed) {
        return request({ url, method, data, auth, retry: false, headers });
      }
      app.clearSession();
      redirectToLoginIfNeeded();
      throw new Error('\u767b\u5f55\u5df2\u5931\u6548\uff0c\u8bf7\u91cd\u65b0\u767b\u5f55');
    }
    throw new Error(error?.data?.message || error?.data?.msg || error?.message || '\u8bf7\u6c42\u5931\u8d25');
  }
}

module.exports = { request };
