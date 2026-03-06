let refreshingPromise = null;
const PRE_REFRESH_WINDOW_MS = 2 * 60 * 1000;

function redirectToLoginIfNeeded() {
  const pages = getCurrentPages();
  const currentRoute = pages[pages.length - 1]?.route || '';
  if (currentRoute !== 'pages/login/login') {
    wx.navigateTo({ url: '/pages/login/login' });
  }
}

function parseApiPayload(payload) {
  if (!payload || typeof payload !== 'object') {
    return payload;
  }

  if (Object.prototype.hasOwnProperty.call(payload, 'code')) {
    const code = Number(payload.code);
    const ok = code === 0 || code === 200;
    if (!ok) {
      throw new Error(payload.message || payload.msg || '\u8bf7\u6c42\u5931\u8d25');
    }
    return Object.prototype.hasOwnProperty.call(payload, 'data') ? payload.data : payload;
  }

  if (Object.prototype.hasOwnProperty.call(payload, 'success')) {
    if (!payload.success) {
      throw new Error(payload.message || '\u8bf7\u6c42\u5931\u8d25');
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

function normalizeRefreshSession(payload, oldSession) {
  const token = payload?.token || payload?.accessToken;
  if (!token) {
    return null;
  }

  const refreshToken = payload?.refreshToken || oldSession?.refreshToken || '';
  const expiresIn = Number(payload?.expiresIn || payload?.expireSeconds || 0);
  const expiresAt = expiresIn > 0 ? Date.now() + expiresIn * 1000 : oldSession?.expiresAt;

  return {
    ...oldSession,
    token,
    refreshToken,
    expiresAt
  };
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
    const payloadData = { refreshToken: oldSession.refreshToken };

    try {
      const payload = await nativeRequest({
        url: '/owner/auth/refresh',
        method: 'POST',
        data: payloadData
      });
      const nextSession = normalizeRefreshSession(payload, oldSession);
      if (!nextSession?.token) {
        return false;
      }
      app.setSession(nextSession);
      return true;
    } catch (error) {
      try {
        const payload = await nativeRequest({
          url: '/admin/auth/refresh',
          method: 'POST',
          data: payloadData
        });
        const nextSession = normalizeRefreshSession(payload, oldSession);
        if (!nextSession?.token) {
          return false;
        }
        app.setSession(nextSession);
        return true;
      } catch (err) {
        return false;
      }
    } finally {
      refreshingPromise = null;
    }
  })();

  return refreshingPromise;
}

function shouldPreRefresh() {
  const app = getApp();
  const session = app.globalData.session;
  if (!session?.token || !session?.refreshToken || !session?.expiresAt) {
    return false;
  }
  return Number(session.expiresAt) - Date.now() <= PRE_REFRESH_WINDOW_MS;
}

function isUnauthorizedError(error) {
  return !!error && typeof error === 'object' && Number(error.statusCode) === 401;
}

async function request({ url, method = 'GET', data, auth = true, retry = true, headers = {} }) {
  const app = getApp();

  if (auth && shouldPreRefresh()) {
    await refreshSessionToken();
  }

  const token = app.globalData.session?.token;
  const header = {
    ...headers,
    ...(auth && token ? { Authorization: `Bearer ${token}` } : {})
  };

  try {
    return await nativeRequest({ url, method, data, header });
  } catch (error) {
    if (auth && retry && isUnauthorizedError(error)) {
      const refreshed = await refreshSessionToken();
      if (refreshed) {
        return request({ url, method, data, auth, retry: false, headers });
      }

      app.clearSession();
      redirectToLoginIfNeeded();
      throw new Error('\u767b\u5f55\u5df2\u5931\u6548\uff0c\u8bf7\u91cd\u65b0\u767b\u5f55');
    }

    if (error instanceof Error) {
      throw error;
    }

    throw new Error(error?.data?.message || error?.data?.msg || '\u8bf7\u6c42\u5931\u8d25');
  }
}

module.exports = { request };
