const { request } = require('../utils/request');

const STATUS_LABEL_MAP = {
  PENDING: '\u5f85\u5904\u7406',
  ASSIGNED: '\u5904\u7406\u4e2d',
  IN_PROGRESS: '\u5904\u7406\u4e2d',
  COMPLETED: '\u5df2\u5b8c\u6210',
  CLOSED: '\u5df2\u5173\u95ed'
};

const CATEGORY_LABEL_MAP = {
  REPAIR: '\u62a5\u4fee',
  COMPLAINT: '\u6295\u8bc9',
  CONSULT: '\u54a8\u8be2',
  OTHER: '\u5176\u4ed6'
};

const PROCESS_ACTION_LABEL_MAP = {
  ACCEPT: '\u4e1a\u4e3b\u53d1\u8d77',
  PROCESS: '\u5904\u7406\u4e2d',
  COMPLETE: '\u5df2\u5b8c\u6210',
  REOPEN: '\u91cd\u65b0\u6253\u5f00'
};
const imagePreviewCache = new Map();

function getSessionUserId() {
  const app = getApp();
  return Number(app.globalData.session?.userId || app.globalData.session?.id || 0);
}

function normalizeCode(value) {
  return String(value || '').toUpperCase();
}

function statusText(value) {
  const code = normalizeCode(value);
  return STATUS_LABEL_MAP[code] || code || '-';
}

function categoryText(value) {
  const code = normalizeCode(value);
  return CATEGORY_LABEL_MAP[code] || code || '-';
}

function actionText(value) {
  const code = normalizeCode(value);
  return PROCESS_ACTION_LABEL_MAP[code] || code || '-';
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

function getApiOrigin() {
  const app = getApp();
  const base = app.globalData.apiBase || '';
  return base.replace(/\/api\/?$/, '');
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
  if (/^feedback:\/\//i.test(url)) return '';

  if (/^data:image\//i.test(url)) return url;
  if (url.startsWith('//')) return `https:${appendRequesterId(url, requesterId)}`;

  if (/^https?:\/\//i.test(url)) {
    return appendRequesterId(url, requesterId);
  }

  if (url.startsWith('/')) {
    return `${getApiOrigin()}${appendRequesterId(url, requesterId)}`;
  }

  // Handle relative api paths like "api/work-orders/..." or "work-orders/...".
  const normalizedPath = url.replace(/^\.?\/*/, '');
  if (/^(api\/)?work-orders\//i.test(normalizedPath)) {
    return `${getApiOrigin()}/${appendRequesterId(normalizedPath, requesterId)}`;
  }

  return appendRequesterId(url, requesterId);
}

function normalizeImageSource(rawImages) {
  if (Array.isArray(rawImages)) {
    return rawImages
      .map((item) => (typeof item === 'string' ? item.trim() : item))
      .filter(Boolean);
  }
  if (typeof rawImages === 'string') {
    const text = rawImages.trim();
    if (!text) return [];
    try {
      const parsed = JSON.parse(text);
      if (Array.isArray(parsed)) {
        return parsed
          .map((item) => (typeof item === 'string' ? item.trim() : item))
          .filter(Boolean);
      }
    } catch (error) {
      // Keep fallback parsing.
    }
    return text
      .replace(/^\[/, '')
      .replace(/\]$/, '')
      .split(/[,|\n]/)
      .map((item) => String(item || '').trim().replace(/^['"]|['"]$/g, ''))
      .filter(Boolean);
  }
  if (rawImages && typeof rawImages === 'object') return [rawImages];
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

function normalizeImageList(rawImages, requesterId) {
  return normalizeImageSource(rawImages)
    .map((item) => normalizeImageUrl(item, requesterId))
    .filter(Boolean);
}

function normalizeWorkOrder(item) {
  const requesterId = getSessionUserId();
  const statusCode = normalizeCode(item.statusCode || item.status);
  const categoryCode = normalizeCode(item.categoryCode || item.category);
  const images = normalizeImageList(
    item.imageUrls || item.images || item.mediaUrls || item.media || item.attachments || [],
    requesterId
  );

  return {
    id: item.id,
    code: item.code || `WO-${item.id}`,
    status: statusCode,
    statusCode,
    statusText: statusText(statusCode),
    category: categoryCode,
    categoryCode,
    categoryText: categoryText(categoryCode),
    locationText: item.locationText || '',
    contentText: item.contentText || '',
    createdAt: formatTime(pickCreatedTime(item)),
    images,
    coverImage: images[0] || '',
    attachmentCount: images.length,
    evaluationSummary: item.evaluationSummary || null
  };
}

async function submitWorkOrder(payload) {
  const body = {
    ownerId: getSessionUserId(),
    category: payload.category,
    contentText: payload.contentText,
    locationText: payload.locationText,
    imageUrls: payload.imageUrls || [],
    attachmentIds: payload.attachmentIds || []
  };

  try {
    return await request({
      url: '/work-orders',
      method: 'POST',
      data: body
    });
  } catch (error) {
    return request({
      url: '/owner/work-orders',
      method: 'POST',
      data: payload
    });
  }
}

async function uploadWorkOrderImage(filePath) {
  const app = getApp();
  const uploaderId = getSessionUserId();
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

async function fetchOwnerWorkOrders(status) {
  const needProcessCompatible = status === 'IN_PROGRESS';
  const query = {
    ownerId: getSessionUserId(),
    page: 0,
    size: 100
  };
  if (status && !needProcessCompatible) {
    query.status = status;
  }

  try {
    const data = await request({
      url: '/work-orders',
      data: query
    });
    const list = data?.content || data || [];
    let normalized = list.map(normalizeWorkOrder);
    if (needProcessCompatible) {
      normalized = normalized.filter((item) => item.status === 'IN_PROGRESS' || item.status === 'ASSIGNED');
    }
    const ordersWithVisuals = await enrichOrderVisuals(normalized);
    return enrichOrderEvaluations(ordersWithVisuals);
  } catch (err) {
    try {
      const data = await request({
        url: '/owner/work-orders',
        data: status && !needProcessCompatible ? { status } : {}
      });
      const list = data?.content || data || [];
      let normalized = list.map(normalizeWorkOrder);
      if (needProcessCompatible) {
        normalized = normalized.filter((item) => item.status === 'IN_PROGRESS' || item.status === 'ASSIGNED');
      }
      const ordersWithVisuals = await enrichOrderVisuals(normalized);
      return enrichOrderEvaluations(ordersWithVisuals);
    } catch (error) {
      return [];
    }
  }
}

async function fetchWorkOrderDetail(workOrderId) {
  try {
    const requesterId = getSessionUserId();
    const data = await request({ url: `/work-orders/${workOrderId}` });
    const detail = normalizeWorkOrder(data || {});
    const attachments = await fetchWorkOrderAttachments(workOrderId);
    const mergedImages = attachments.length ? attachments : detail.images;
    const [displayImages, initialRawImages] = await Promise.all([
      resolveImagePreviewList(mergedImages),
      fetchInitialWorkOrderImages(workOrderId, requesterId),
    ]);
    const initialDisplayImages = await resolveImagePreviewList(initialRawImages);
    return {
      ...detail,
      images: displayImages.length ? displayImages : mergedImages,
      coverImage: (displayImages[0] || mergedImages[0] || ''),
      initialImages: initialDisplayImages.length ? initialDisplayImages : initialRawImages,
      evaluationSummary: data?.evaluationSummary || null,
      completedBy: data?.completedBy || null,
      ownerId: data?.ownerId || detail.ownerId || null
    };
  } catch (err) {
    try {
      const requesterId = getSessionUserId();
      const data = await request({ url: `/owner/work-orders/${workOrderId}` });
      const detail = normalizeWorkOrder(data || {});
      const attachments = await fetchWorkOrderAttachments(workOrderId);
      const mergedImages = attachments.length ? attachments : detail.images;
      const [displayImages, initialRawImages] = await Promise.all([
        resolveImagePreviewList(mergedImages),
        fetchInitialWorkOrderImages(workOrderId, requesterId),
      ]);
      const initialDisplayImages = await resolveImagePreviewList(initialRawImages);
      return {
        ...detail,
        images: displayImages.length ? displayImages : mergedImages,
        coverImage: (displayImages[0] || mergedImages[0] || ''),
        initialImages: initialDisplayImages.length ? initialDisplayImages : initialRawImages,
      };
    } catch (error) {
      return null;
    }
  }
}

async function fetchEvaluationTags() {
  try {
    const data = await request({ url: '/work-orders/evaluation-tags' });
    return data?.content || data || [];
  } catch (error) {
    return [];
  }
}

async function fetchWorkOrderEvaluation(workOrderId) {
  const ownerId = getSessionUserId();
  if (!ownerId) return null;
  try {
    const data = await request({
      url: `/work-orders/${workOrderId}/evaluation`,
      data: { ownerId }
    });
    return data?.content || data || null;
  } catch (error) {
    return null;
  }
}

async function submitWorkOrderEvaluation(workOrderId, payload) {
  const ownerId = getSessionUserId();
  return request({
    url: `/work-orders/${workOrderId}/evaluate`,
    method: 'POST',
    data: {
      ownerId,
      star: payload.star,
      commentText: payload.commentText || '',
      tagIds: payload.tagIds || []
    }
  });
}

async function updateWorkOrderEvaluation(workOrderId, payload) {
  const ownerId = getSessionUserId();
  return request({
    url: `/work-orders/${workOrderId}/evaluate`,
    method: 'PUT',
    data: {
      ownerId,
      star: payload.star,
      commentText: payload.commentText || '',
      tagIds: payload.tagIds || []
    }
  });
}

async function fetchWorkOrderAttachments(workOrderId) {
  const requesterId = getSessionUserId();
  if (!requesterId) return [];
  try {
    const data = await request({
      url: `/work-orders/${workOrderId}/attachments`,
      data: { requesterId }
    });
    const list = data?.content || data || [];
    return list.map((item) => normalizeImageUrl(item.url, requesterId)).filter(Boolean);
  } catch (error) {
    return [];
  }
}

async function enrichOrderVisuals(orders) {
  const requesterId = getSessionUserId();
  if (!requesterId || !orders.length) return orders;

  const enriched = await Promise.all(
    orders.map(async (order) => {
      if (order.attachmentCount > 0 && order.coverImage) {
        const displayImages = await resolveImagePreviewList(order.images || []);
        const displayCover = await resolveImagePreviewUrl(order.coverImage);
        return {
          ...order,
          images: displayImages.length ? displayImages : (order.images || []),
          coverImage: displayCover || (order.coverImage || '')
        };
      }
      try {
        const data = await request({
          url: `/work-orders/${order.id}/attachments`,
          data: { requesterId }
        });
        const list = data?.content || data || [];
        const urls = list
          .map((item) => normalizeImageUrl(item, requesterId))
          .filter(Boolean);

        if (!urls.length) {
          const timelineData = await request({ url: `/work-orders/${order.id}/timeline` });
          const timeline = timelineData?.content || timelineData || [];
          const fromTimeline = timeline
            .flatMap((entry) => normalizeImageSource(entry.mediaUrls || entry.images || entry.imageUrls || ''))
            .map((url) => normalizeImageUrl(url, requesterId))
            .filter(Boolean);
          const deduped = [...new Set(fromTimeline)];
          if (!deduped.length) return order;
          const displayImages = await resolveImagePreviewList(deduped);
          const finalImages = displayImages.length ? displayImages : deduped;
          return {
            ...order,
            images: finalImages,
            coverImage: finalImages[0] || deduped[0],
            attachmentCount: finalImages.length
          };
        }

        const displayImages = await resolveImagePreviewList(urls);
        const finalImages = displayImages.length ? displayImages : urls;
        return {
          ...order,
          images: finalImages,
          coverImage: finalImages[0] || urls[0],
          attachmentCount: finalImages.length
        };
      } catch (error) {
        return order;
      }
    })
  );

  return enriched;
}

async function enrichOrderEvaluations(orders) {
  if (!orders.length) return orders;

  const enriched = await Promise.all(
    orders.map(async (order) => {
      if (order.evaluationSummary) {
        return order;
      }
      if (order.status !== 'COMPLETED' && order.status !== 'CLOSED') {
        return order;
      }
      const evaluation = await fetchWorkOrderEvaluation(order.id);
      if (!evaluation) {
        return order;
      }
      return {
        ...order,
        evaluationSummary: {
          star: evaluation.star,
          commentText: evaluation.commentText || '',
          evaluatedAt: evaluation.createdAt || ''
        }
      };
    })
  );

  return enriched;
}

async function fetchWorkOrderTimeline(workOrderId) {
  try {
    const [data, attachmentMetaMap] = await Promise.all([
      request({ url: `/work-orders/${workOrderId}/timeline` }),
      fetchWorkOrderAttachmentMeta(workOrderId)
    ]);
    return normalizeTimelineWithMedia(data?.content || data || [], getSessionUserId(), attachmentMetaMap);
  } catch (err) {
    try {
      const [data, attachmentMetaMap] = await Promise.all([
        request({ url: `/owner/work-orders/${workOrderId}/timeline` }),
        fetchWorkOrderAttachmentMeta(workOrderId)
      ]);
      return normalizeTimelineWithMedia(data?.content || data || [], getSessionUserId(), attachmentMetaMap);
    } catch (error) {
      return [];
    }
  }
}

function normalizeTimeline(rows) {
  const list = Array.isArray(rows) ? rows : [];
  return list.map((item) => ({
    ...item,
    action: item.action || actionText(item.actionType),
    operator: item.operator || (item.operatorId ? `\u5904\u7406\u4eba${item.operatorId}` : '\u7cfb\u7edf'),
    createdAt: formatTime(pickCreatedTime(item)),
    description: item.description || item.contentText || '-'
  }));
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

function resolveInitialTimelineImageUrls(rows, requesterId) {
  const list = Array.isArray(rows) ? rows : [];
  const startLog = list.find((item) => String(item.actionType || item.action || '').toUpperCase() === 'ACCEPT')
    || list.find((item) => String(item.actionText || item.action || '').includes('发起'));
  if (!startLog) return [];

  const fromMediaItems = normalizeImageSource(startLog.mediaItems || [])
    .filter((media) => {
      if (!media || typeof media !== 'object') return false;
      if (Object.prototype.hasOwnProperty.call(media, 'isImage')) return !!media.isImage;
      return true;
    })
    .map((media) => (typeof media === 'object' ? media.url || media.imageUrl || media.fileUrl || '' : media))
    .map((url) => normalizeImageUrl(url, requesterId))
    .filter(Boolean);

  if (fromMediaItems.length) return [...new Set(fromMediaItems)];

  const fromRaw = normalizeImageSource(
    startLog.mediaUrls || startLog.images || startLog.imageUrls || startLog.attachmentUrls || ''
  )
    .map((url) => normalizeImageUrl(url, requesterId))
    .filter(Boolean);

  return [...new Set(fromRaw)];
}

async function fetchInitialWorkOrderImages(workOrderId, requesterId) {
  if (!requesterId) return [];
  try {
    const data = await request({ url: `/work-orders/${workOrderId}/timeline` });
    return resolveInitialTimelineImageUrls(data?.content || data || [], requesterId);
  } catch (err) {
    try {
      const data = await request({ url: `/owner/work-orders/${workOrderId}/timeline` });
      return resolveInitialTimelineImageUrls(data?.content || data || [], requesterId);
    } catch (error) {
      return [];
    }
  }
}

async function fetchWorkOrderAttachmentMeta(workOrderId) {
  const requesterId = getSessionUserId();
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

module.exports = {
  submitWorkOrder,
  uploadWorkOrderImage,
  fetchOwnerWorkOrders,
  fetchWorkOrderDetail,
  fetchWorkOrderTimeline,
  fetchWorkOrderAttachments,
  fetchEvaluationTags,
  fetchWorkOrderEvaluation,
  submitWorkOrderEvaluation,
  updateWorkOrderEvaluation
};

