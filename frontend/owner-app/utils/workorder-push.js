function buildSocketUrl(apiBase) {
  const base = String(apiBase || '').replace(/\/api\/?$/, '');
  if (!base) {
    return '';
  }
  if (base.startsWith('https://')) {
    return `${base.replace('https://', 'wss://')}/ws`;
  }
  if (base.startsWith('http://')) {
    return `${base.replace('http://', 'ws://')}/ws`;
  }
  return '';
}

function connectWorkOrderPush({ onOpen, onClose, onError, onMessage } = {}) {
  const app = getApp();
  const url = buildSocketUrl(app.globalData.apiBase);
  if (!url) {
    return null;
  }
  const task = wx.connectSocket({ url });
  task.onOpen(() => onOpen && onOpen());
  task.onClose((evt) => onClose && onClose(evt));
  task.onError((evt) => onError && onError(evt));
  task.onMessage((evt) => onMessage && onMessage(evt));
  return task;
}

function closeWorkOrderPush(task) {
  if (!task || typeof task.close !== 'function') {
    return;
  }
  try {
    task.close();
  } catch (error) {
    // ignore socket close errors
  }
}

module.exports = {
  connectWorkOrderPush,
  closeWorkOrderPush,
};
