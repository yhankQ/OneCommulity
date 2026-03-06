const { request } = require('../utils/request');

const STATUS_TEXT_MAP = {
  PENDING: '待处理',
  ASSIGNED: '处理中',
  IN_PROGRESS: '处理中',
  COMPLETED: '已完成',
  CLOSED: '已关闭'
};

const CATEGORY_TEXT_MAP = {
  REPAIR: '报修',
  COMPLAINT: '投诉',
  CONSULT: '咨询',
  OTHER: '其他'
};

const ACTION_TEXT_MAP = {
  CREATE: '已创建',
  ASSIGN: '已指派',
  BATCH_ASSIGN: '批量指派',
  CLAIM: '已接单',
  ACCEPT: '业主发起',
  PROCESS: '处理中',
  COMPLETE: '已完成',
  REOPEN: '重新打开',
  DELETE: '已删除'
};

const imagePreviewCache = new Map();

function getUserId() {
  const app = getApp();
  return Number(app.globalData.session?.userId || 0);
}

function getApiOrigin() {
  const app = getApp();
  const base = app.globalData.apiBase || '';
  return base.replace(/\/api\/?$/, '');
}

function toCode(value) {
  return String(value || '').toUpperCase();
}

function formatTime(value) {
  if (!value) return '-';
  return String(value).replace('T', ' ').slice(0, 19);
}

function pickCreatedTime(item) {
  if (!item || typeof item !== 'object') return '';
  return item.createdAt
    || item.createTime
    || item.created_time
    || item.createdDate
    || item.submitTime
    || item.gmtCreate
    || '';
}

function extractRawImageUrl(raw) {
  if (!raw) return '';
  if (typeof raw === 'string') return raw;
  if (typeof raw === 'object') {
    return raw.url || raw.fileUrl || raw.imageUrl || raw.thumbUrl || raw.path || raw.src || '';
  }
  return '';
}

function appendRequesterId(url, requesterId) {
  if (requesterId <= 0) return url;
  if (!/work-orders\/attachments\/\d+\/content/i.test(url)) return url;
  if (/[?&]requesterId=/.test(url)) return url;
  return `${url}${url.includes('?') ? '&' : '?'}requesterId=${requesterId}`;
}

function normalizeImageUrl(rawUrl, requesterId) {
  let url = String(extractRawImageUrl(rawUrl) || '').trim();
  if (!url) return '';

  if (/^data:image\//i.test(url)) return url;
  if (url.startsWith('//')) return `https:${appendRequesterId(url, requesterId)}`;
  if (/^https?:\/\//i.test(url)) return appendRequesterId(url, requesterId);
  if (url.startsWith('/')) return `${getApiOrigin()}${appendRequesterId(url, requesterId)}`;

  const normalizedPath = url.replace(/^\.?\/*/, '');
  if (/^(api\/)?work-orders\//i.test(normalizedPath)) {
    return `${getApiOrigin()}/${appendRequesterId(normalizedPath, requesterId)}`;
  }
  return appendRequesterId(url, requesterId);
}

function normalizeImageSource(rawImages) {
  if (Array.isArray(rawImages)) return rawImages;
  if (typeof rawImages === 'string') {
    return rawImages
      .split(',')
      .map((item) => item.trim())
      .filter(Boolean);
  }
  return [];
}

function parseAttachmentId(url) {
  const match = String(url || '').match(/\/attachments\/(\d+)\/content/i);
  return match ? Number(match[1]) : 0;
}

function isImageUrl(url) {
  const lower = String(url || '').toLowerCase();
  return /\.(png|jpe?g|gif|webp|bmp|svg)(\?|$)/i.test(lower) || /^data:image\//i.test(lower);
}

function normalizeImageList(rawImages, requesterId) {
  return normalizeImageSource(rawImages)
    .map((item) => normalizeImageUrl(item, requesterId))
    .filter(Boolean);
}

function isAttachmentContentUrl(url) {
  return /\/work-orders\/attachments\/\d+\/content/i.test(String(url || ''));
}

function getAuthHeader() {
  const app = getApp();
  const token = app.globalData.session?.token;
  if (!token) return {};
  return { Authorization: `Bearer ${token}` };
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

async function resolveImagePreviewUrl(url) {
  const raw = String(url || '').trim();
  if (!raw || !isAttachmentContentUrl(raw)) return raw;

  const cached = imagePreviewCache.get(raw);
  if (cached) {
    return typeof cached === 'string' ? cached : cached.catch(() => raw);
  }

  const loading = downloadImageAsPreview(raw)
    .then((preview) => {
      imagePreviewCache.set(raw, preview || raw);
      return preview || raw;
    })
    .catch(() => {
      imagePreviewCache.delete(raw);
      return raw;
    });

  imagePreviewCache.set(raw, loading);
  return loading;
}

async function resolveImagePreviewList(urls) {
  const list = Array.isArray(urls) ? urls.filter(Boolean) : [];
  if (!list.length) return [];
  const previews = await Promise.all(list.map((url) => resolveImagePreviewUrl(url)));
  return previews.filter(Boolean);
}

function normalizeOrder(order) {
  const statusCode = toCode(order.status || order.statusCode);
  const categoryCode = toCode(order.category || order.categoryCode);
  const requesterId = getUserId();
  const images = normalizeImageList(
    order.imageUrls || order.images || order.mediaUrls || order.media || order.attachments || [],
    requesterId
  );

  return {
    ...order,
    status: statusCode,
    statusCode,
    statusText: STATUS_TEXT_MAP[statusCode] || statusCode || '-',
    category: categoryCode,
    categoryCode,
    categoryText: CATEGORY_TEXT_MAP[categoryCode] || categoryCode || '-',
    createdAt: formatTime(pickCreatedTime(order)),
    images,
    coverImage: images[0] || '',
    attachmentCount: images.length
  };
}

function normalizeTimeline(rows) {
  return (rows || []).map((item) => {
    const actionCode = toCode(item.actionType || item.action);
    const operatorText = item.operator
      || item.operatorName
      || (item.operatorId ? `员工${item.operatorId}` : '系统');
    const assigneeText = item.assigneeName
      || item.toUserName
      || item.toName
      || (item.toUserId ? `员工${item.toUserId}` : '');
    const description = item.description || item.contentText || '';
    return {
      ...item,
      actionType: actionCode,
      actionText: ACTION_TEXT_MAP[actionCode] || actionCode || '-',
      operatorText,
      assigneeText,
      description,
      createdAt: formatTime(pickCreatedTime(item))
    };
  });
}

function normalizeTimelineWithMedia(rows, requesterId, attachmentMetaMap) {
  const list = normalizeTimeline(rows);
  return list.map((item) => {
    const mediaUrls = normalizeImageSource(item.mediaUrls || item.images || item.imageUrls || '')
      .map((url) => normalizeImageUrl(url, requesterId))
      .filter(Boolean);
    const mediaItems = mediaUrls.map((url, idx) => {
      const attachmentId = parseAttachmentId(url);
      const meta = attachmentMetaMap.get(attachmentId) || {};
      const contentType = String(meta.contentType || '').toLowerCase();
      const isAttachmentContent = /\/work-orders\/attachments\/\d+\/content/i.test(url);
      const isImage = contentType.startsWith('image/')
        || isImageUrl(url)
        || isImageUrl(meta.fileName || '')
        || (isAttachmentContent && !contentType);
      return {
        url,
        isImage,
        name: meta.fileName || `附件${idx + 1}`,
      };
    });
    return {
      ...item,
      mediaItems,
      imageUrlsText: mediaItems.filter((x) => x.isImage).map((x) => x.url).join('||'),
    };
  });
}

async function fetchWorkOrderAttachmentMeta(workOrderId) {
  const requesterId = getUserId();
  if (!requesterId) return new Map();
  try {
    const data = await request({
      url: `/work-orders/${workOrderId}/attachments`,
      data: { requesterId }
    });
    const list = data?.content || data || [];
    const map = new Map();
    list.forEach((item) => {
      const id = Number(item.attachmentId || item.id || 0);
      if (!id) return;
      map.set(id, {
        fileName: item.fileName || '',
        contentType: item.contentType || '',
      });
    });
    return map;
  } catch (error) {
    return new Map();
  }
}

async function fetchWorkOrderAttachments(workOrderId) {
  const requesterId = getUserId();
  if (!requesterId) return [];
  try {
    const data = await request({
      url: `/work-orders/${workOrderId}/attachments`,
      data: { requesterId }
    });
    const list = data?.content || data || [];
    return list.map((item) => normalizeImageUrl(item, requesterId)).filter(Boolean);
  } catch (error) {
    return [];
  }
}

async function fetchWorkOrderDetail(workOrderId) {
  try {
    const data = await request({ url: `/work-orders/${workOrderId}` });
    const detail = normalizeOrder(data || {});
    const attachments = await fetchWorkOrderAttachments(workOrderId);
    const mergedImages = attachments.length ? attachments : detail.images;
    const displayImages = await resolveImagePreviewList(mergedImages);
    return {
      ...detail,
      images: displayImages.length ? displayImages : mergedImages,
      coverImage: displayImages[0] || mergedImages[0] || ''
    };
  } catch (error) {
    const data = await request({ url: `/owner/work-orders/${workOrderId}` });
    const detail = normalizeOrder(data || {});
    const attachments = await fetchWorkOrderAttachments(workOrderId);
    const mergedImages = attachments.length ? attachments : detail.images;
    const displayImages = await resolveImagePreviewList(mergedImages);
    return {
      ...detail,
      images: displayImages.length ? displayImages : mergedImages,
      coverImage: displayImages[0] || mergedImages[0] || ''
    };
  }
}

async function fetchWorkOrderTimeline(workOrderId) {
  try {
    const [data, attachmentMetaMap] = await Promise.all([
      request({ url: `/work-orders/${workOrderId}/timeline` }),
      fetchWorkOrderAttachmentMeta(workOrderId)
    ]);
    return normalizeTimelineWithMedia(data?.content || data || [], getUserId(), attachmentMetaMap);
  } catch (error) {
    const [data, attachmentMetaMap] = await Promise.all([
      request({ url: `/owner/work-orders/${workOrderId}/timeline` }),
      fetchWorkOrderAttachmentMeta(workOrderId)
    ]);
    return normalizeTimelineWithMedia(data?.content || data || [], getUserId(), attachmentMetaMap);
  }
}

async function uploadWorkOrderImage(filePath) {
  const app = getApp();
  const uploaderId = getUserId();
  return new Promise((resolve) => {
    wx.uploadFile({
      url: `${app.globalData.apiBase}/work-orders/attachments/upload`,
      filePath,
      name: 'file',
      formData: { uploaderId },
      header: getAuthHeader(),
      success: (res) => {
        try {
          const payload = JSON.parse(res.data || '{}');
          const data = payload?.data || payload || {};
          const url = normalizeImageUrl(data.url, uploaderId) || filePath;
          resolve({
            url,
            attachmentId: data.attachmentId || null
          });
        } catch (error) {
          resolve({ url: filePath, attachmentId: null });
        }
      },
      fail: () => resolve({ url: filePath, attachmentId: null })
    });
  });
}

module.exports = {
  fetchWorkOrderDetail,
  fetchWorkOrderTimeline,
  uploadWorkOrderImage,
};
