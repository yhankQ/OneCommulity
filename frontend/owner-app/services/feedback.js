const { request } = require('../utils/request');

function getOwnerId() {
  const app = getApp();
  return app.globalData.session?.userId || 0;
}

const FEEDBACK_STATUS_LABELS = {
  PENDING: '\u5f85\u53d7\u7406',
  ACCEPTED: '\u5df2\u53d7\u7406',
  PROCESSING: '\u5904\u7406\u4e2d',
  REPLIED: '\u5df2\u56de\u590d',
  CLOSED: '\u5df2\u5173\u95ed',
  REJECTED: '\u5df2\u9a73\u56de'
};

const FEEDBACK_TYPE_LABELS = {
  COMPLAINT: '\u6295\u8bc9',
  SUGGESTION: '\u5efa\u8bae',
  REPORT: '\u4e3e\u62a5',
  PRAISE: '\u8868\u626c'
};

const FEEDBACK_URGENCY_LABELS = {
  NORMAL: '\u666e\u901a',
  URGENT: '\u7d27\u6025',
  VERY_URGENT: '\u975e\u5e38\u7d27\u6025'
};

const FEEDBACK_EXPECTED_TIME_LABELS = {
  IMMEDIATE: '\u7acb\u5373\u5904\u7406',
  IN_24H: '24\u5c0f\u65f6\u5185',
  IN_3D: '3\u5929\u5185',
  IN_7D: '1\u5468\u5185'
};

const FEEDBACK_PROGRESS_ACTION_LABELS = {
  CREATE: '\u5df2\u63d0\u4ea4',
  URGE: '\u5df2\u50ac\u529e',
  OWNER_COMMENT: '\u8ffd\u52a0\u8bf4\u660e',
  EVALUATE: '\u5df2\u8bc4\u4ef7',
  ACCEPT: '\u5df2\u53d7\u7406',
  ASSIGN: '\u5df2\u6307\u6d3e',
  PROCESS: '\u5904\u7406\u4e2d',
  REPLY: '\u7269\u4e1a\u56de\u590d',
  CLOSE: '\u5df2\u5173\u95ed',
  REJECT: '\u5df2\u9a73\u56de',
  TO_WORK_ORDER: '\u5df2\u8f6c\u5de5\u5355'
};

function normalizeCode(value) {
  return String(value || '').toUpperCase();
}

function formatTime(text) {
  if (!text) return '-';
  return String(text).replace('T', ' ').slice(0, 19);
}

function mapFeedbackRow(item) {
  const statusCode = normalizeCode(item.statusCode);
  const typeCode = normalizeCode(item.typeCode);
  const urgencyCode = normalizeCode(item.urgencyCode);
  const expectedTimeCode = normalizeCode(item.expectedTimeCode);

  return {
    ...item,
    statusCode,
    statusText: FEEDBACK_STATUS_LABELS[statusCode] || statusCode || '-',
    typeCode,
    typeText: FEEDBACK_TYPE_LABELS[typeCode] || typeCode || '-',
    urgencyCode,
    urgencyText: FEEDBACK_URGENCY_LABELS[urgencyCode] || urgencyCode || '-',
    expectedTimeCode,
    expectedTimeText: FEEDBACK_EXPECTED_TIME_LABELS[expectedTimeCode] || expectedTimeCode || '-',
    createdAt: formatTime(item.createdAt)
  };
}

async function createFeedback(payload) {
  return request({
    url: '/owner/feedback',
    method: 'POST',
    data: {
      ownerId: getOwnerId(),
      typeCode: payload.typeCode,
      subTypeCode: payload.subTypeCode,
      title: payload.title,
      contentText: payload.contentText,
      locationText: payload.locationText,
      anonymousFlag: !!payload.anonymousFlag,
      confidentialFlag: !!payload.confidentialFlag,
      mediaUrls: payload.mediaUrls || [],
      expectedTimeCode: payload.expectedTimeCode || 'IN_24H',
      urgencyCode: payload.urgencyCode || 'NORMAL'
    }
  });
}

async function listFeedback(status, page = 0, size = 20) {
  const ownerId = getOwnerId();
  const query = { ownerId, page, size };
  if (status) {
    query.status = status;
  }
  const data = await request({
    url: '/owner/feedback',
    data: query
  });
  return (data?.content || []).map(mapFeedbackRow);
}

async function detailFeedback(id) {
  const ownerId = getOwnerId();
  const data = await request({
    url: `/owner/feedback/${id}`,
    data: { ownerId }
  });
  const detail = mapFeedbackRow(data || {});
  const progressList = Array.isArray(detail.progressList) ? detail.progressList : [];
  return {
    ...detail,
    progressList: progressList.map((item) => ({
      ...item,
      actionText: FEEDBACK_PROGRESS_ACTION_LABELS[normalizeCode(item.actionType)] || item.actionType || '-',
      createdAt: formatTime(item.createdAt)
    }))
  };
}

async function urgeFeedback(id) {
  const ownerId = getOwnerId();
  return request({
    url: `/owner/feedback/${id}/urge?ownerId=${ownerId}`,
    method: 'POST'
  });
}

async function commentFeedback(id, contentText) {
  return request({
    url: `/owner/feedback/${id}/comment`,
    method: 'POST',
    data: {
      ownerId: getOwnerId(),
      contentText
    }
  });
}

async function evaluateFeedback(id, star, evaluateText) {
  return request({
    url: `/owner/feedback/${id}/evaluate`,
    method: 'POST',
    data: {
      ownerId: getOwnerId(),
      star,
      evaluateText
    }
  });
}

async function fetchFeedbackTypeConfigs() {
  const data = await request({
    url: '/owner/feedback/configs/types'
  });
  return data || [];
}

async function fetchFeedbackReplyTemplates() {
  const data = await request({
    url: '/owner/feedback/configs/reply-templates'
  });
  return data || [];
}

module.exports = {
  createFeedback,
  listFeedback,
  detailFeedback,
  urgeFeedback,
  commentFeedback,
  evaluateFeedback,
  fetchFeedbackTypeConfigs,
  fetchFeedbackReplyTemplates
};