const { request } = require('../utils/request');

function getSessionUserId() {
  const app = getApp();
  return app.globalData.session?.userId || 0;
}

async function uploadOwnerVehiclePhoto(filePath) {
  const app = getApp();
  return new Promise((resolve, reject) => {
    wx.uploadFile({
      url: `${app.globalData.apiBase}/owner/vehicles/upload-photo`,
      filePath,
      name: 'file',
      header: {
        Authorization: `Bearer ${app.globalData.session?.token || ''}`
      },
      success: (res) => {
        try {
          const payload = JSON.parse(res.data || '{}');
          const data = payload?.data || payload || {};
          if (data?.url) {
            resolve(data.url);
            return;
          }
          reject(new Error('\u4e0a\u4f20\u8fd4\u56de\u4e3a\u7a7a'));
        } catch (error) {
          reject(new Error('\u4e0a\u4f20\u54cd\u5e94\u89e3\u6790\u5931\u8d25'));
        }
      },
      fail: () => reject(new Error('\u4e0a\u4f20\u5931\u8d25'))
    });
  });
}

async function fetchOwnerVehicles() {
  const ownerId = getSessionUserId();
  if (!ownerId) {
    return [];
  }
  return request({ url: '/owner/vehicles', data: { ownerId } });
}

async function createOwnerVehicle(payload) {
  return request({
    url: '/owner/vehicles/register',
    method: 'POST',
    data: {
      ownerId: getSessionUserId(),
      plateNo: payload.plateNo,
      brand: payload.brand,
      model: payload.model,
      color: payload.color,
      houseNo: payload.houseNo,
      photoUrl: payload.photoUrl
    }
  });
}

async function updateOwnerVehicle(vehicleId, payload) {
  return request({
    url: `/owner/vehicles/${vehicleId}`,
    method: 'PUT',
    data: {
      ownerId: getSessionUserId(),
      brand: payload.brand,
      model: payload.model,
      color: payload.color,
      houseNo: payload.houseNo,
      photoUrl: payload.photoUrl
    }
  });
}

async function deleteOwnerVehicle(vehicleId) {
  const ownerId = getSessionUserId();
  return request({
    url: `/owner/vehicles/${vehicleId}?ownerId=${ownerId}`,
    method: 'DELETE'
  });
}

async function unbindOwnerVehicle(vehicleId) {
  const ownerId = getSessionUserId();
  return request({
    url: `/owner/vehicles/${vehicleId}/unbind?ownerId=${ownerId}`,
    method: 'POST'
  });
}

async function fetchOwnerFeeOrders() {
  const ownerId = getSessionUserId();
  if (!ownerId) {
    return [];
  }
  return request({ url: '/owner/vehicles/fee-orders', data: { ownerId } });
}

async function fetchOwnerSpaces() {
  const ownerId = getSessionUserId();
  if (!ownerId) {
    return [];
  }
  return request({ url: '/owner/vehicles/spaces', data: { ownerId } });
}

async function fetchOwnerParkingRecords() {
  const ownerId = getSessionUserId();
  if (!ownerId) {
    return [];
  }
  return request({ url: '/owner/vehicles/parking-records', data: { ownerId } });
}

async function fetchOwnerVisitorRecords() {
  const ownerId = getSessionUserId();
  if (!ownerId) {
    return [];
  }
  return request({ url: '/owner/vehicles/visitor-records', data: { ownerId } });
}

async function registerOwnerVisitorVehicle(payload) {
  return request({
    url: '/owner/vehicles/visitor-register',
    method: 'POST',
    data: {
      ownerId: getSessionUserId(),
      plateNo: payload.plateNo,
      spaceId: payload.spaceId || null,
      reserveStartAt: payload.reserveStartAt,
      reserveEndAt: payload.reserveEndAt,
      noteText: payload.noteText || ''
    }
  });
}

async function payOwnerFeeOrder(orderId) {
  const ownerId = getSessionUserId();
  return request({
    url: `/owner/vehicles/fee-orders/${orderId}/pay?ownerId=${ownerId}`,
    method: 'POST'
  });
}

module.exports = {
  fetchOwnerVehicles,
  createOwnerVehicle,
  updateOwnerVehicle,
  uploadOwnerVehiclePhoto,
  deleteOwnerVehicle,
  unbindOwnerVehicle,
  fetchOwnerFeeOrders,
  fetchOwnerSpaces,
  payOwnerFeeOrder,
  fetchOwnerParkingRecords,
  fetchOwnerVisitorRecords,
  registerOwnerVisitorVehicle
};
