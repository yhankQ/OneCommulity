const { request } = require('../utils/request');

async function listNotices() {
  return request({ url: '/notices' });
}

module.exports = { listNotices };
