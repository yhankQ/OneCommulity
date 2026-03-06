const { request } = require('../utils/request');

function normalizeLoginResult(payload) {
  const body = payload?.data && typeof payload.data === 'object' ? payload.data : payload || {};
  const bindRequired = !!(body.bindRequired || body.needBindMobile || body.needBind);

  if (bindRequired) {
    return {
      bindRequired: true,
      wechatOpenId: body.wechatOpenId || body.openId || ''
    };
  }

  const user = body.user || body.userInfo || {};
  const profile = body.profile || {};

  return {
    bindRequired: false,
    token: body.token || body.accessToken || '',
    refreshToken: body.refreshToken || '',
    expiresIn: Number(body.expiresIn || body.expireSeconds || 0),
    userId: body.userId || user.id || 0,
    name: body.name || user.name || user.nickname || profile.name || '业主用户',
    building: body.building || user.building || profile.building || '-',
    phone: body.phone || body.mobile || user.mobile || user.phone || profile.phone || ''
  };
}

async function wechatLoginByCode(code) {
  const payload = await request({
    url: '/owner/auth/wechat-code-login',
    method: 'POST',
    data: { code },
    auth: false
  });
  return normalizeLoginResult(payload);
}

async function bindMobileAndLogin(payload) {
  const result = await request({
    url: '/owner/auth/wechat-bind-mobile',
    method: 'POST',
    data: payload,
    auth: false
  });
  return normalizeLoginResult(result);
}

module.exports = {
  wechatLoginByCode,
  bindMobileAndLogin
};
