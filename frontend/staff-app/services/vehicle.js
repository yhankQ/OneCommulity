const { request } = require('../utils/request');

function getUserId() {
  const app = getApp();
  return app.globalData.session?.userId || 0;
}

async function listPendingVehicles(page = 0, size = 20) {
  return request({ url: '/admin/vehicles', data: { status: 'PENDING', page, size } });
}

async function auditVehicle(id, status, remark) {
  return request({
    url: `/admin/vehicles/${id}/audit`,
    method: 'PATCH',
    data: { status, remark: remark || '' }
  });
}

async function listVehicleAlerts(page = 0, size = 20) {
  return request({ url: '/admin/vehicles/alerts', data: { page, size, status: 'OPEN' } });
}

async function handleVehicleAlert(id, detailText) {
  return request({
    url: `/admin/vehicles/alerts/${id}`,
    method: 'PATCH',
    data: {
      handlerId: getUserId(),
      status: 'RESOLVED',
      detailText: detailText || '\u5df2\u73b0\u573a\u5904\u7406'
    }
  });
}

module.exports = { listPendingVehicles, auditVehicle, listVehicleAlerts, handleVehicleAlert };
