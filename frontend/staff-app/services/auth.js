const { request } = require('../utils/request');

async function passwordLogin(mobile, password) {
  return request({
    url: '/admin/auth/password-login',
    method: 'POST',
    data: { mobile, password },
    auth: false
  });
}

async function fetchMe(userId) {
  return request({ url: '/admin/auth/me', data: { userId } });
}

async function changePassword(userId, oldPassword, newPassword) {
  return request({
    url: '/admin/auth/change-password',
    method: 'POST',
    data: { userId, oldPassword, newPassword }
  });
}

module.exports = { passwordLogin, fetchMe, changePassword };
