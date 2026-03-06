const { ensureLogin } = require('../../utils/auth-guard');
const { listMyWorkOrders, claimWorkOrder } = require('../../services/workorder');

const TAB_STATUS = [
  { label: '待接单', value: 'PENDING' },
  { label: '处理中', value: 'IN_PROGRESS' },
  { label: '已完成', value: 'COMPLETED' }
];

Page({
  data: {
    tabs: TAB_STATUS,
    activeTab: 0,
    currentStatusLabel: '待接单',
    orders: []
  },

  async onShow() {
    if (!ensureLogin()) return;
    this.applyPresetStatus();
    await this.loadOrders();
  },

  applyPresetStatus() {
    const preset = String(wx.getStorageSync('staff_workorder_status') || '').toUpperCase();
    if (preset && ['PENDING', 'IN_PROGRESS', 'COMPLETED'].includes(preset)) {
      const index = TAB_STATUS.findIndex((item) => item.value === preset);
      this.setData({
        activeTab: index >= 0 ? index : 0,
        currentStatusLabel: TAB_STATUS[index >= 0 ? index : 0].label
      });
    }
    wx.removeStorageSync('staff_workorder_status');
  },

  async loadOrders() {
    try {
      const current = this.data.tabs[this.data.activeTab] || TAB_STATUS[0];
      const data = await listMyWorkOrders(current.value, 0, 50);
      this.setData({ orders: data?.content || data || [] });
    } catch (error) {
      wx.showToast({ title: error.message || '\u52a0\u8f7d\u5931\u8d25', icon: 'none' });
    }
  },

  async changeStatus(e) {
    const rawIndex = Number(e.currentTarget.dataset.index);
    const index = Number.isFinite(rawIndex) ? rawIndex : 0;
    const current = this.data.tabs[index] || TAB_STATUS[0];
    this.setData({
      activeTab: index,
      currentStatusLabel: current.label
    });
    await this.loadOrders();
  },

  noop() {},

  goDetail(e) {
    const { id } = e.currentTarget.dataset;
    wx.navigateTo({ url: `/pages/workorder-detail/workorder-detail?id=${id}` });
  },

  async claim(e) {
    const { id } = e.currentTarget.dataset;
    try {
      await claimWorkOrder(id);
      wx.showToast({ title: '\u63a5\u5355\u6210\u529f\uff0c\u8bf7\u5b8c\u5584\u5904\u7406\u8bb0\u5f55', icon: 'none' });
      setTimeout(() => {
        wx.navigateTo({ url: `/pages/workorder-detail/workorder-detail?id=${id}` });
      }, 200);
      await this.loadOrders();
    } catch (error) {
      wx.showToast({ title: error.message || '\u63a5\u5355\u5931\u8d25', icon: 'none' });
    }
  }
});
