const {
  getWorkOrderDetail,
  getWorkOrderTimeline,
  addProcessLog,
  completeWorkOrder,
  uploadWorkOrderImage
} = require('../../services/workorder');
const {
  getImSessionByWorkOrder,
  createImSessionByWorkOrder,
  listImMessages,
  sendImTextMessage,
  sendImImageMessage,
  markImRead
} = require('../../services/im');
const { ensureLogin } = require('../../utils/auth-guard');

function getCurrentUserId() {
  const app = getApp();
  return Number(app.globalData.session?.userId || app.globalData.session?.id || 0);
}

function pad2(num) {
  return String(num).padStart(2, '0');
}

function formatDateTimeLocal(date) {
  return `${date.getFullYear()}-${pad2(date.getMonth() + 1)}-${pad2(date.getDate())} ${pad2(date.getHours())}:${pad2(date.getMinutes())}:${pad2(date.getSeconds())}`;
}

function formatTime(text) {
  if (!text) return '-';
  const raw = String(text).trim();
  if (!raw) return '-';
  const normalized = raw.includes('T') ? raw : raw.replace(' ', 'T');
  const parsed = new Date(normalized);
  if (!Number.isNaN(parsed.getTime())) {
    return formatDateTimeLocal(parsed);
  }
  return raw.replace('T', ' ').slice(0, 19);
}

function normalizeMessageContent(message) {
  const type = String(message.msgType || '').toUpperCase();
  const text = message.filteredContent || message.content || '';
  if (type === 'TEXT') return text;
  if (type === 'IMAGE') return '[\u56fe\u7247\u6d88\u606f]';
  if (type === 'VOICE') return '[\u8bed\u97f3\u6d88\u606f]';
  if (type === 'TEXT_FROM_VOICE') return `[\u8bed\u97f3\u8f6c\u5199] ${text}`;
  return text || '[\u6d88\u606f]';
}

function parseImFileContent(content) {
  const raw = String(content || '');
  if (!raw) return { name: '', url: '' };
  if (!raw.includes('|')) return { name: '', url: raw };
  const [name, url] = raw.split('|');
  return { name: String(name || ''), url: String(url || '') };
}

function getApiOrigin() {
  const app = getApp();
  const base = app.globalData.apiBase || '';
  return base.replace(/\/api\/?$/, '');
}

function normalizeImImageUrl(rawUrl, requesterId) {
  const raw = String(rawUrl || '').trim();
  if (!raw) return '';
  if (/^feedback:\/\//i.test(raw)) return '';
  let url = raw;
  if (url.startsWith('//')) {
    url = `https:${url}`;
  } else if (url.startsWith('/')) {
    url = `${getApiOrigin()}${url}`;
  } else if (!/^https?:\/\//i.test(url) && /^(api\/)?work-orders\//i.test(url.replace(/^\.?\/*/, ''))) {
    url = `${getApiOrigin()}/${url.replace(/^\.?\/*/, '')}`;
  }
  if (requesterId > 0 && /\/work-orders\/attachments\/\d+\/content/i.test(url) && !/[?&]requesterId=/.test(url)) {
    url = `${url}${url.includes('?') ? '&' : '?'}requesterId=${requesterId}`;
  }
  return url;
}

function isDisplayableImageUrl(url) {
  const text = String(url || '').trim();
  if (!text || /^feedback:\/\//i.test(text)) return false;
  if (/^https?:\/\//i.test(text) || /^data:image\//i.test(text) || /^wxfile:\/\//i.test(text)) return true;
  return /\.(png|jpe?g|gif|webp|bmp|svg)(\?|$)/i.test(text);
}

function getFileNameFromPath(path) {
  const raw = String(path || '');
  const normalized = raw.replace(/\\/g, '/');
  const parts = normalized.split('/');
  return parts[parts.length - 1] || `image_${Date.now()}.jpg`;
}

function parseMediaUrls(text) {
  return String(text || '')
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean);
}

function pickWorkOrderImages(detail, timeline, requesterId) {
  const logs = Array.isArray(timeline) ? timeline : [];
  const startLog = logs.find((item) => {
    const action = String(item.actionType || item.action || '').toUpperCase();
    return action === 'ACCEPT';
  });
  const startImages = parseMediaUrls(startLog?.mediaUrls || '')
    .map((url) => normalizeImImageUrl(url, requesterId))
    .filter((url) => isDisplayableImageUrl(url));
  if (startImages.length) return startImages;
  return (detail?.images || [])
    .map((url) => normalizeImImageUrl(url, requesterId))
    .filter((url) => isDisplayableImageUrl(url));
}

Page({
  data: {
    id: null,
    detail: null,
    loading: true,
    timeline: [],
    processText: '',
    uploadImages: [],
    imSessionId: null,
    imMessages: [],
    imInput: '',
    imSending: false,
    imLastAnchor: ''
  },

  isFinalStatus(status) {
    const code = String(status || '').toUpperCase();
    return code === 'COMPLETED' || code === 'CLOSED';
  },

  onLoad(options) {
    this.setData({ id: Number(options.id) || null });
  },

  async onShow() {
    if (!ensureLogin()) return;
    await this.loadData();
  },

  onHide() {
    this.stopImPolling();
  },

  onUnload() {
    this.stopImPolling();
  },

  async loadData() {
    if (!this.data.id) return;
    try {
      this.setData({ loading: true });
      const currentUserId = getCurrentUserId();
      const [detail, timeline] = await Promise.all([
        getWorkOrderDetail(this.data.id),
        getWorkOrderTimeline(this.data.id)
      ]);
      const workOrderImages = pickWorkOrderImages(detail, timeline, currentUserId);
      const finalDetail = {
        ...(detail || {}),
        images: workOrderImages,
      };
      this.setData({ detail: finalDetail, timeline: timeline || [], loading: false });
      await this.loadImSessionAndMessages(this.data.id);
    } catch (error) {
      this.setData({ loading: false });
      wx.showToast({ title: error.message || '\u52a0\u8f7d\u5931\u8d25', icon: 'none' });
    }
  },

  stopImPolling() {
    if (this.imPollTimer) {
      clearInterval(this.imPollTimer);
      this.imPollTimer = null;
    }
  },

  async loadImSessionAndMessages(workOrderId) {
    try {
      let session = await getImSessionByWorkOrder(workOrderId);
      if (!session?.id) {
        session = await createImSessionByWorkOrder(workOrderId);
      }
      const sessionId = Number(session?.id || 0);
      if (!sessionId) return;

      this.setData({ imSessionId: sessionId });
      await this.loadImMessages(sessionId);
      this.startImPolling(sessionId);
    } catch (error) {
      // ignore IM load failure
    }
  },

  startImPolling(sessionId) {
    this.stopImPolling();
    this.imPollTimer = setInterval(() => {
      this.loadImMessages(sessionId);
    }, 6000);
  },

  async loadImMessages(sessionId) {
    try {
      const rows = await listImMessages(sessionId);
      const userId = getCurrentUserId();
      const ownerId = Number(this.data.detail?.ownerId || 0);
      const imMessages = (rows || []).map((item) => {
        const senderId = Number(item.senderId || 0);
        const msgType = String(item.msgType || '').toUpperCase();
        const imageInfo = msgType === 'IMAGE' ? parseImFileContent(item.content || item.filteredContent || '') : { url: '' };
        return {
          id: item.id,
          msgType,
          senderId,
          mine: senderId === userId,
          senderName: senderId === userId
            ? '\u6211'
            : (item.senderName || (ownerId > 0 && senderId === ownerId ? '\u4e1a\u4e3b' : `\u7528\u6237${senderId || ''}`)),
          content: normalizeMessageContent(item),
          imageUrl: normalizeImImageUrl(imageInfo.url || '', userId),
          createdAt: formatTime(item.createdAt)
        };
      });
      const last = imMessages.length ? imMessages[imMessages.length - 1] : null;
      this.setData({ imMessages, imLastAnchor: last ? `msg-${last.id}` : '' });
      if (userId > 0) await markImRead(sessionId, userId);
    } catch (error) {
      // ignore poll error
    }
  },

  onImInput(e) {
    this.setData({ imInput: e.detail.value || '' });
  },

  async onImSend() {
    const text = String(this.data.imInput || '').trim();
    const sessionId = Number(this.data.imSessionId || 0);
    const userId = getCurrentUserId();
    if (this.isFinalStatus(this.data.detail?.status)) {
      wx.showToast({ title: '\u5de5\u5355\u5df2\u5b8c\u5de5\uff0c\u4e0d\u80fd\u7ee7\u7eed\u5728\u7ebf\u6c9f\u901a', icon: 'none' });
      return;
    }
    if (!sessionId || !userId) return;
    if (!text) {
      wx.showToast({ title: '\u8bf7\u8f93\u5165\u6d88\u606f\u5185\u5bb9', icon: 'none' });
      return;
    }
    if (this.data.imSending) return;

    this.setData({ imSending: true });
    try {
      await sendImTextMessage(sessionId, userId, text);
      this.setData({ imInput: '' });
      await this.loadImMessages(sessionId);
    } catch (error) {
      wx.showToast({ title: error.message || '\u53d1\u9001\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ imSending: false });
    }
  },

  async onImSendImage() {
    const sessionId = Number(this.data.imSessionId || 0);
    const userId = getCurrentUserId();
    if (this.isFinalStatus(this.data.detail?.status)) {
      wx.showToast({ title: '\u5de5\u5355\u5df2\u5b8c\u5de5\uff0c\u4e0d\u80fd\u7ee7\u7eed\u5728\u7ebf\u6c9f\u901a', icon: 'none' });
      return;
    }
    if (!sessionId || !userId || this.data.imSending) return;
    try {
      const choose = await wx.chooseMedia({ count: 1, mediaType: ['image'], sourceType: ['camera', 'album'] });
      const filePath = choose?.tempFiles?.[0]?.tempFilePath;
      if (!filePath) return;
      this.setData({ imSending: true });
      const uploaded = await uploadWorkOrderImage(filePath);
      const imageUrl = uploaded?.url || '';
      if (!imageUrl) {
        wx.showToast({ title: '\u56fe\u7247\u4e0a\u4f20\u5931\u8d25', icon: 'none' });
        return;
      }
      const fileName = getFileNameFromPath(filePath);
      await sendImImageMessage(sessionId, userId, `${fileName}|${imageUrl}`);
      await this.loadImMessages(sessionId);
    } catch (error) {
      wx.showToast({ title: error.message || '\u53d1\u9001\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ imSending: false });
    }
  },

  previewImMessageImage(e) {
    const id = Number(e.currentTarget.dataset.id || 0);
    const images = (this.data.imMessages || [])
      .filter((item) => item.msgType === 'IMAGE' && item.imageUrl)
      .map((item) => item.imageUrl);
    if (!images.length) return;
    const current = (this.data.imMessages || []).find((item) => Number(item.id) === id && item.imageUrl)?.imageUrl || images[0];
    wx.previewImage({ current, urls: images });
  },

  previewTimelineImage(e) {
    const current = String(e.currentTarget.dataset.url || '');
    const urlsText = String(e.currentTarget.dataset.urls || '');
    const urls = urlsText.split('||').map((x) => x.trim()).filter(Boolean);
    if (!urls.length || !current) return;
    wx.previewImage({ current, urls });
  },

  downloadTimelineFile(e) {
    const url = String(e.currentTarget.dataset.url || '');
    if (!url) return;
    wx.downloadFile({
      url,
      success: (res) => {
        if (res.statusCode >= 200 && res.statusCode < 300 && res.tempFilePath) {
          wx.openDocument({
            filePath: res.tempFilePath,
            showMenu: true,
            fail: () => wx.showToast({ title: '\u6587\u4ef6\u4e0b\u8f7d\u6210\u529f\uff0c\u8bf7\u5728\u4e0b\u8f7d\u5217\u8868\u67e5\u770b', icon: 'none' }),
          });
          return;
        }
        wx.showToast({ title: '\u4e0b\u8f7d\u5931\u8d25', icon: 'none' });
      },
      fail: () => wx.showToast({ title: '\u4e0b\u8f7d\u5931\u8d25', icon: 'none' }),
    });
  },

  onProcessInput(e) {
    this.setData({ processText: e.detail.value });
  },

  previewImage(e) {
    const index = Number(e.currentTarget.dataset.index || 0);
    const images = this.data.detail?.images || [];
    if (!images.length) return;
    wx.previewImage({ current: images[index], urls: images });
  },

  async uploadPhoto() {
    try {
      const choose = await wx.chooseMedia({ count: 3, mediaType: ['image'], sourceType: ['camera', 'album'] });
      const tempFiles = choose.tempFiles || [];
      if (!tempFiles.length) return;
      const uploadedUrls = [];
      for (const file of tempFiles) {
        const filePath = file?.tempFilePath;
        if (!filePath) continue;
        const uploaded = await uploadWorkOrderImage(filePath);
        if (uploaded?.url) uploadedUrls.push(uploaded.url);
      }
      this.setData({ uploadImages: [...this.data.uploadImages, ...uploadedUrls].slice(0, 6) });
      wx.showToast({ title: '\u4e0a\u4f20\u6210\u529f', icon: 'success' });
    } catch (error) {
      wx.showToast({ title: '\u4e0a\u4f20\u5931\u8d25', icon: 'none' });
    }
  },

  async submitAction(mode) {
    if (this.isFinalStatus(this.data.detail?.status)) {
      wx.showToast({ title: '\u5de5\u5355\u5df2\u5b8c\u6210\uff0c\u4e0d\u80fd\u518d\u63d0\u4ea4\u8fdb\u5ea6', icon: 'none' });
      return;
    }

    const text = String(this.data.processText || '').trim();
    const images = this.data.uploadImages || [];
    if (!text && !images.length) {
      wx.showToast({ title: '\u8bf7\u586b\u5199\u5904\u7406\u8bf4\u660e\u6216\u4e0a\u4f20\u56fe\u7247', icon: 'none' });
      return;
    }
    try {
      await addProcessLog(this.data.id, {
        contentText: text || '\u4e0a\u4f20\u73b0\u573a\u56fe\u7247',
        mediaUrls: images
      });

      if (mode === 'COMPLETE') {
        await completeWorkOrder(this.data.id, text || '\u79fb\u52a8\u7aef\u5b8c\u5de5');
        wx.showToast({ title: '\u5b8c\u5de5\u6210\u529f', icon: 'success' });
      } else {
        wx.showToast({ title: '\u8fdb\u5ea6\u5df2\u4fdd\u5b58', icon: 'success' });
      }
      this.setData({ processText: '', uploadImages: [] });
      await this.loadData();
    } catch (error) {
      const tip = mode === 'COMPLETE' ? '\u5b8c\u5de5\u5931\u8d25' : '\u63d0\u4ea4\u5931\u8d25';
      wx.showToast({ title: error.message || tip, icon: 'none' });
    }
  },

  submitProcess() {
    return this.submitAction('PROCESS');
  },

  complete() {
    return this.submitAction('COMPLETE');
  }
});
