const { request } = require('../utils/request');

function getSessionUserId() {
  const app = getApp();
  return app.globalData.session?.userId || 0;
}

async function fetchSupportNotifications() {
  const userId = getSessionUserId();
  if (!userId) {
    return [];
  }
  const data = await request({
    url: '/im/notifications',
    data: { userId }
  });
  return Array.isArray(data) ? data : [];
}

module.exports = {
  fetchSupportNotifications
};
