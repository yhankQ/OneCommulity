const { request } = require('../utils/request');

const STATUS_TEXT_MAP = {
  DRAFT: '\u8349\u7a3f',
  PUBLISHED: '\u5df2\u53d1\u5e03',
  EXPIRED: '\u5df2\u8fc7\u671f',
  REVOKED: '\u5df2\u64a4\u56de'
};

const LEVEL_TEXT_MAP = {
  NORMAL: '\u5e38\u89c4',
  URGENT: '\u7d27\u6025'
};

function getSessionUserId() {
  const app = getApp();
  return Number(app.globalData.session?.userId || 0);
}

function normalizeNotice(item) {
  const statusCode = String(item.status || '').toUpperCase();
  const levelCode = String(item.level || '').toUpperCase();
  return {
    id: item.id,
    title: item.title || '-',
    status: statusCode || '',
    statusText: STATUS_TEXT_MAP[statusCode] || statusCode || '-',
    level: LEVEL_TEXT_MAP[levelCode] || item.level || '\u5e38\u89c4',
    publishTime: item.publishTime || item.createdAt || '-',
    summary: item.summary || item.contentText || '',
    contentRich: item.contentRich || item.content || `<p>${item.summary || ''}</p>`
  };
}

async function fetchOwnerNotices() {
  const userId = getSessionUserId();
  const query = userId > 0 ? { userId } : undefined;
  try {
    const data = await request({ url: '/notices', data: query });
    const list = data?.content || data || [];
    return list.map(normalizeNotice);
  } catch (err) {
    try {
      const data = await request({ url: '/owner/notices', data: query });
      const list = data?.content || data || [];
      return list.map(normalizeNotice);
    } catch (error) {
      return [];
    }
  }
}

async function fetchNoticeDetail(noticeId) {
  try {
    const notices = await fetchOwnerNotices();
    return notices.find((item) => String(item.id) === String(noticeId)) || null;
  } catch (err) {
    return null;
  }
}

module.exports = { fetchOwnerNotices, fetchNoticeDetail };