const { request } = require('../utils/request');

async function getImSessionByWorkOrder(workOrderId) {
  return request({
    url: `/im/sessions/by-work-order/${workOrderId}`
  });
}

async function createImSessionByWorkOrder(workOrderId) {
  return request({
    url: `/im/sessions/by-work-order/${workOrderId}`,
    method: 'POST'
  });
}

async function listImMessages(sessionId) {
  const data = await request({
    url: `/im/sessions/${sessionId}/messages`
  });
  return Array.isArray(data) ? data : [];
}

async function sendImTextMessage(sessionId, senderId, content) {
  return sendImMessage(sessionId, senderId, 'TEXT', content);
}

async function sendImImageMessage(sessionId, senderId, content) {
  return sendImMessage(sessionId, senderId, 'IMAGE', content);
}

async function sendImMessage(sessionId, senderId, msgType, content) {
  return request({
    url: `/im/sessions/${sessionId}/messages`,
    method: 'POST',
    data: {
      senderId,
      msgType,
      content
    }
  });
}

async function markImRead(sessionId, userId) {
  return request({
    url: `/im/sessions/${sessionId}/mark-read`,
    method: 'POST',
    data: { userId }
  });
}

module.exports = {
  getImSessionByWorkOrder,
  createImSessionByWorkOrder,
  listImMessages,
  sendImMessage,
  sendImTextMessage,
  sendImImageMessage,
  markImRead
};
