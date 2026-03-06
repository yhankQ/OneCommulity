const { request } = require('../utils/request');

function getSessionUserId() {
  const app = getApp();
  return Number(app.globalData.session?.userId || 0);
}

async function fetchOwnerProfile() {
  const ownerId = getSessionUserId();
  if (!ownerId) return null;
  return request({
    url: '/owner/profile',
    data: { ownerId }
  });
}

async function updateOwnerProfile(payload) {
  const ownerId = getSessionUserId();
  if (!ownerId) throw new Error('未登录');
  return request({
    url: '/owner/profile',
    method: 'PUT',
    data: {
      ownerId,
      name: payload?.name,
      buildings: payload?.buildings
    }
  });
}

async function cancelOwnerAccount() {
  const ownerId = getSessionUserId();
  if (!ownerId) throw new Error('未登录');
  return request({
    url: '/owner/profile',
    method: 'DELETE',
    data: { ownerId }
  });
}

module.exports = {
  fetchOwnerProfile,
  updateOwnerProfile,
  cancelOwnerAccount
};
