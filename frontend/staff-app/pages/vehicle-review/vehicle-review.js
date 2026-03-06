const { ensureLogin } = require('../../utils/auth-guard');
const { listPendingVehicles, auditVehicle, listVehicleAlerts, handleVehicleAlert } = require('../../services/vehicle');

function isSuperAdmin(role) {
  return String(role || '').toUpperCase() === 'ADMIN';
}

Page({
  data: {
    vehicles: [],
    alerts: [],
    canAudit: false
  },

  async onShow() {
    if (!ensureLogin()) return;
    const app = getApp();
    const role = app.globalData.profile?.role || app.globalData.session?.role || '';
    this.setData({ canAudit: isSuperAdmin(role) });
    await this.loadData();
  },

  async loadData() {
    try {
      const [vehicleRes, alertRes] = await Promise.all([
        listPendingVehicles(0, 50),
        listVehicleAlerts(0, 20)
      ]);
      this.setData({
        vehicles: vehicleRes?.content || vehicleRes || [],
        alerts: alertRes?.content || alertRes || []
      });
    } catch (error) {
      wx.showToast({ title: error.message || '加载失败', icon: 'none' });
    }
  },

  async approve(e) {
    if (!this.data.canAudit) {
      wx.showToast({ title: '仅超管可审核车辆', icon: 'none' });
      return;
    }
    const { id } = e.currentTarget.dataset;
    try {
      await auditVehicle(id, 'APPROVED', '移动端审核通过');
      wx.showToast({ title: '已通过', icon: 'success' });
      await this.loadData();
    } catch (error) {
      wx.showToast({ title: error.message || '操作失败', icon: 'none' });
    }
  },

  async reject(e) {
    if (!this.data.canAudit) {
      wx.showToast({ title: '仅超管可审核车辆', icon: 'none' });
      return;
    }
    const { id } = e.currentTarget.dataset;
    try {
      await auditVehicle(id, 'REJECTED', '资料不完整');
      wx.showToast({ title: '已驳回', icon: 'success' });
      await this.loadData();
    } catch (error) {
      wx.showToast({ title: error.message || '操作失败', icon: 'none' });
    }
  },

  async resolveAlert(e) {
    const { id } = e.currentTarget.dataset;
    try {
      await handleVehicleAlert(id, '移动端处理完成');
      wx.showToast({ title: '已处理', icon: 'success' });
      await this.loadData();
    } catch (error) {
      wx.showToast({ title: error.message || '处理失败', icon: 'none' });
    }
  }
});
