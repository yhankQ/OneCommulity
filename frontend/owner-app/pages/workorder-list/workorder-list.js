const { fetchOwnerWorkOrders } = require('../../services/workorder');
const { ensureLogin } = require('../../utils/auth-guard');

const TAB_STATUS = [
  { label: '\u5168\u90e8', value: '' },
  { label: '\u5f85\u5904\u7406', value: 'PENDING' },
  { label: '\u5904\u7406\u4e2d', value: 'IN_PROGRESS' },
  { label: '\u5df2\u5b8c\u6210', value: 'COMPLETED' }
];

Page({
  data: {
    tabs: TAB_STATUS,
    starArray: [1, 2, 3, 4, 5],
    activeTab: 0,
    currentStatusLabel: '\u5168\u90e8',
    evalFilter: 'ALL',
    orders: [],
    filteredOrders: []
  },

  onShow() {
    if (!ensureLogin()) return;
    this.loadData();
  },

  async loadData() {
    const current = this.data.tabs[this.data.activeTab] || TAB_STATUS[0];
    const status = current.value;
    try {
      const orders = await fetchOwnerWorkOrders(status);
      this.setData({ orders, currentStatusLabel: current.label });
      this.applyEvalFilter();
    } catch (error) {
      this.setData({ orders: [], filteredOrders: [], currentStatusLabel: current.label });
      wx.showToast({ title: error.message || '\u5de5\u5355\u52a0\u8f7d\u5931\u8d25', icon: 'none' });
    }
  },

  onTabChange(e) {
    const index = Number(e.currentTarget.dataset.index);
    this.setData({ activeTab: index });
    this.loadData();
  },

  onEvalFilterChange(e) {
    const value = e.currentTarget.dataset.value;
    this.setData({ evalFilter: value });
    this.applyEvalFilter();
  },

  applyEvalFilter() {
    const { orders, evalFilter } = this.data;
    const filteredOrders = (orders || []).filter((item) => {
      const hasEvaluation = !!item.evaluationSummary;
      if (evalFilter === 'EVALUATED') return hasEvaluation;
      if (evalFilter === 'UNEVALUATED') return !hasEvaluation;
      return true;
    });
    this.setData({ filteredOrders });
  },

  goSubmit() {
    wx.navigateTo({ url: '/pages/workorder-submit/workorder-submit' });
  },

  goDetail(e) {
    const { id } = e.currentTarget.dataset;
    wx.navigateTo({ url: `/pages/workorder-detail/workorder-detail?id=${id}` });
  }
});
