const {
  getWorkOrderDetail,
  getWorkOrderTimeline,
  uploadWorkOrderImage
} = require('../../services/workorder-staff-clone');
const {
  fetchEvaluationTags,
  fetchWorkOrderEvaluation,
  submitWorkOrderEvaluation,
  updateWorkOrderEvaluation,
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

const previewUrlCache = new Map();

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

function normalizeEvalTags(tags, selectedTagIds) {
  const selectedSet = new Set((selectedTagIds || []).map((id) => Number(id)));
  return (tags || []).map((tag) => {
    const id = Number(tag.id || tag.tagId || 0);
    return {
      ...tag,
      id,
      selected: selectedSet.has(id),
    };
  });
}

function normalizeDisplayName(name) {
  const value = String(name || '').trim();
  if (!value || value === '-' || value.toLowerCase() === 'null' || value.toLowerCase() === 'undefined') return '';
  return value;
}

function buildImParticipantNameMap(detail, timeline) {
  const map = {};
  const put = (id, name) => {
    const userId = Number(id || 0);
    const userName = normalizeDisplayName(name);
    if (userId > 0 && userName) {
      map[userId] = userName;
    }
  };

  put(detail?.processorId || detail?.acceptedBy, detail?.processorName || detail?.acceptedByName);
  put(detail?.completedBy, detail?.completedByName);

  (Array.isArray(timeline) ? timeline : []).forEach((row) => {
    put(row?.operatorId, row?.operatorName || row?.operatorText);
    put(row?.toUserId, row?.toUserName || row?.toName || row?.assigneeText);
    put(row?.assigneeId, row?.assigneeName || row?.assigneeText);
  });

  return map;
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

function getAuthHeader() {
  const app = getApp();
  const token = app.globalData.session?.token;
  if (!token) return {};
  return { Authorization: `Bearer ${token}` };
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
  if (Array.isArray(text)) {
    return text
      .map((item) => {
        if (typeof item === 'string') return item;
        if (item && typeof item === 'object') return item.url || item.fileUrl || item.imageUrl || item.path || item.src || '';
        return '';
      })
      .map((item) => String(item || '').trim())
      .filter(Boolean);
  }
  const raw = String(text || '').trim();
  if (!raw) return [];
  try {
    const parsed = JSON.parse(raw);
    if (Array.isArray(parsed)) return parseMediaUrls(parsed);
  } catch (error) {
    // keep fallback parse
  }
  return raw
    .replace(/^\[/, '')
    .replace(/\]$/, '')
    .split(/[,|\n]/)
    .map((item) => String(item || '').trim().replace(/^['"]|['"]$/g, ''))
    .filter(Boolean);
}

function isAttachmentContentUrl(url) {
  return /\/work-orders\/attachments\/\d+\/content/i.test(String(url || ''));
}

function downloadImageAsPreview(url) {
  return new Promise((resolve) => {
    wx.downloadFile({
      url,
      header: getAuthHeader(),
      success: (res) => {
        if (res.statusCode >= 200 && res.statusCode < 300 && res.tempFilePath) {
          resolve(res.tempFilePath);
          return;
        }
        resolve(url);
      },
      fail: () => resolve(url)
    });
  });
}

async function resolvePreviewUrl(url) {
  const raw = String(url || '').trim();
  if (!raw || !isAttachmentContentUrl(raw)) return raw;

  const cached = previewUrlCache.get(raw);
  if (cached) {
    return typeof cached === 'string' ? cached : cached.catch(() => raw);
  }

  const loading = downloadImageAsPreview(raw)
    .then((preview) => {
      previewUrlCache.set(raw, preview || raw);
      return preview || raw;
    })
    .catch(() => {
      previewUrlCache.delete(raw);
      return raw;
    });

  previewUrlCache.set(raw, loading);
  return loading;
}

async function resolvePreviewList(urls) {
  const list = Array.isArray(urls) ? urls.filter(Boolean) : [];
  if (!list.length) return [];
  const resolved = await Promise.all(list.map((url) => resolvePreviewUrl(url)));
  return resolved.filter(Boolean);
}

async function normalizeTimelinePreview(timeline) {
  const rows = Array.isArray(timeline) ? timeline : [];
  const mapped = await Promise.all(rows.map(async (item) => {
    const mediaItems = Array.isArray(item.mediaItems) ? item.mediaItems : [];
    if (!mediaItems.length) return item;
    const nextItems = await Promise.all(mediaItems.map(async (media) => {
      if (!media?.isImage || !media.url) return media;
      const previewUrl = await resolvePreviewUrl(media.url);
      return { ...media, url: previewUrl || media.url };
    }));
    return {
      ...item,
      mediaItems: nextItems,
      imageUrlsText: nextItems.filter((x) => x.isImage && x.url).map((x) => x.url).join('||')
    };
  }));
  return mapped;
}

function pickWorkOrderImages(detail, timeline, requesterId) {
  const logs = Array.isArray(timeline) ? timeline : [];
  const startLog = logs.find((item) => {
    const action = String(item.actionType || item.action || '').toUpperCase();
    return action === 'ACCEPT';
  });
  const startLogImages = Array.isArray(startLog?.mediaItems)
    ? startLog.mediaItems
      .filter((x) => x && x.isImage && x.url)
      .map((x) => x.url)
      .filter(Boolean)
    : [];
  if (startLogImages.length) return startLogImages;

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
    evaluation: null,
    evalTags: [],
    showEvalForm: false,
    evalStar: 5,
    evalComment: '',
    selectedTagIds: [],
    evalSubmitting: false,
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
      const [detail, timelineRaw, tags, evaluation] = await Promise.all([
        getWorkOrderDetail(this.data.id),
        getWorkOrderTimeline(this.data.id),
        fetchEvaluationTags(),
        fetchWorkOrderEvaluation(this.data.id),
      ]);
      const timeline = await normalizeTimelinePreview(timelineRaw || []);
      const rawWorkOrderImages = pickWorkOrderImages(detail, timeline, currentUserId);
      const workOrderImages = await resolvePreviewList(rawWorkOrderImages);
      const finalDetail = {
        ...(detail || {}),
        images: workOrderImages,
      };
      const selectedTagIds = (evaluation?.tags || [])
        .map((t) => Number(t.id || t.tagId || 0))
        .filter((x) => x > 0);

      this.setData({
        detail: finalDetail,
        timeline: timeline || [],
        evaluation,
        evalTags: normalizeEvalTags(tags, selectedTagIds),
        showEvalForm: !evaluation && finalDetail?.status === 'COMPLETED',
        evalStar: evaluation?.star || 5,
        evalComment: evaluation?.commentText || '',
        selectedTagIds,
        loading: false
      });
      await this.loadImSessionAndMessages(this.data.id);
    } catch (error) {
      this.setData({ loading: false });
      wx.showToast({ title: error.message || '\u52a0\u8f7d\u5931\u8d25', icon: 'none' });
    }
  },

  startEditEvaluation() {
    this.setData({
      showEvalForm: true,
      evalTags: normalizeEvalTags(this.data.evalTags, this.data.selectedTagIds),
    });
  },

  selectStar(e) {
    const star = Number(e.currentTarget.dataset.star || 5);
    this.setData({ evalStar: star });
  },

  toggleTag(e) {
    const tagId = Number(e.currentTarget.dataset.id || 0);
    if (!tagId) return;
    const selectedTagIds = [...this.data.selectedTagIds];
    const idx = selectedTagIds.indexOf(tagId);
    if (idx >= 0) selectedTagIds.splice(idx, 1);
    else selectedTagIds.push(tagId);
    this.setData({
      selectedTagIds,
      evalTags: normalizeEvalTags(this.data.evalTags, selectedTagIds),
    });
  },

  onCommentInput(e) {
    this.setData({ evalComment: e.detail.value || '' });
  },

  async submitEvaluation() {
    const { detail, evalStar, evalComment, selectedTagIds, evaluation, evalSubmitting } = this.data;
    if (evalSubmitting || !detail?.id) return;
    if (!selectedTagIds.length && !String(evalComment || '').trim()) {
      wx.showToast({ title: '请填写评价内容或选择标签', icon: 'none' });
      return;
    }

    this.setData({ evalSubmitting: true });
    try {
      if (evaluation) {
        await updateWorkOrderEvaluation(detail.id, {
          star: evalStar,
          commentText: evalComment,
          tagIds: selectedTagIds,
        });
      } else {
        await submitWorkOrderEvaluation(detail.id, {
          star: evalStar,
          commentText: evalComment,
          tagIds: selectedTagIds,
        });
      }
      wx.showToast({ title: '评价已提交', icon: 'success' });
      await this.loadData();
    } catch (error) {
      wx.showToast({ title: error.message || '提交失败，请重试', icon: 'none' });
    } finally {
      this.setData({ evalSubmitting: false });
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
      const mineId = ownerId > 0 ? ownerId : userId;
      const participantNameMap = buildImParticipantNameMap(this.data.detail, this.data.timeline);
      const imMessages = await Promise.all((rows || []).map(async (item) => {
        const senderId = Number(item.senderId || 0);
        const senderRole = String(item.senderRole || item.senderType || item.role || '').toUpperCase();
        const msgType = String(item.msgType || '').toUpperCase();
        const imageInfo = msgType === 'IMAGE' ? parseImFileContent(item.content || item.filteredContent || '') : { url: '' };
        const normalizedImageUrl = normalizeImImageUrl(imageInfo.url || '', userId);
        const imageUrl = msgType === 'IMAGE' ? await resolvePreviewUrl(normalizedImageUrl) : '';
        const mine = (senderId > 0 && (senderId === mineId || senderId === userId))
          || senderRole === 'OWNER';
        const senderName = mine
          ? '\u6211'
          : (normalizeDisplayName(item.senderName)
            || normalizeDisplayName(participantNameMap[senderId])
            || '\u7269\u4e1a\u4eba\u5458');
        return {
          id: item.id,
          msgType,
          senderId,
          mine,
          senderName,
          content: normalizeMessageContent(item),
          imageUrl,
          createdAt: formatTime(item.createdAt)
        };
      }));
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
      header: getAuthHeader(),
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

  previewImage(e) {
    const index = Number(e.currentTarget.dataset.index || 0);
    const images = this.data.detail?.images || [];
    if (!images.length) return;
    wx.previewImage({ current: images[index], urls: images });
  },
});
