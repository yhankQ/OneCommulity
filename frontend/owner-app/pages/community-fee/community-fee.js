const { ensureLogin } = require('../../utils/auth-guard');
const { fetchOwnerFeeOrders, payOwnerFeeOrder } = require('../../services/vehicle');

const STATUS_OPTIONS = [
  { label: '\u5168\u90e8', value: 'ALL' },
  { label: '\u5f85\u7f34\u8d39', value: 'UNPAID' },
  { label: '\u5df2\u7f34\u8d39', value: 'PAID' }
];

function toAmount(value) {
  const num = Number(value);
  return Number.isFinite(num) ? num : 0;
}

function formatAmount(value) {
  return toAmount(value).toFixed(2);
}

function normalizeStatus(status) {
  return String(status || '').toUpperCase();
}

function statusLabel(status) {
  const normalized = normalizeStatus(status);
  if (normalized === 'PAID') return '\u5df2\u7f34\u8d39';
  if (normalized === 'UNPAID') return '\u5f85\u7f34\u8d39';
  return normalized || '-';
}

function orderTypeLabel(type) {
  const normalized = String(type || '').toUpperCase();
  if (normalized === 'MONTHLY') return '\u6708\u79df';
  if (normalized === 'TEMP') return '\u4e34\u505c';
  if (normalized === 'PROPERTY') return '\u7269\u4e1a';
  return normalized || '\u8d39\u7528';
}

function formatTime(text) {
  if (!text) return '-';
  return String(text).replace('T', ' ').slice(0, 16);
}

Page({
  data: {
    loading: false,
    payingId: null,
    statusOptions: STATUS_OPTIONS,
    activeStatus: 'ALL',
    feeOrders: [],
    visibleOrders: [],
    summary: {
      total: 0,
      unpaidCount: 0,
      unpaidAmount: '0.00',
      paidAmount: '0.00'
    }
  },

  onShow() {
    if (!ensureLogin()) return;
    this.loadData();
  },

  onPullDownRefresh() {
    this.loadData().finally(() => wx.stopPullDownRefresh());
  },

  async loadData() {
    this.setData({ loading: true });
    try {
      const rows = await fetchOwnerFeeOrders();
      const feeOrders = (rows || []).map((item) => ({
        id: item.id,
        orderNo: item.orderNo || `ORDER-${item.id || ''}`,
        orderType: orderTypeLabel(item.orderType),
        amountText: formatAmount(item.amount),
        amountNumber: toAmount(item.amount),
        status: normalizeStatus(item.status),
        statusText: statusLabel(item.status),
        dueAtText: formatTime(item.dueAt),
        paidAtText: formatTime(item.paidAt),
        remark: item.remark || ''
      }));

      const unpaidRows = feeOrders.filter((item) => item.status !== 'PAID');
      const paidRows = feeOrders.filter((item) => item.status === 'PAID');
      const unpaidAmount = unpaidRows.reduce((sum, item) => sum + item.amountNumber, 0);
      const paidAmount = paidRows.reduce((sum, item) => sum + item.amountNumber, 0);

      this.setData({
        feeOrders,
        summary: {
          total: feeOrders.length,
          unpaidCount: unpaidRows.length,
          unpaidAmount: formatAmount(unpaidAmount),
          paidAmount: formatAmount(paidAmount)
        }
      });
      this.applyFilter(this.data.activeStatus);
    } catch (error) {
      wx.showToast({ title: error.message || '\u52a0\u8f7d\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ loading: false });
    }
  },

  onSwitchStatus(e) {
    const { status } = e.currentTarget.dataset;
    this.applyFilter(status || 'ALL');
  },

  applyFilter(activeStatus) {
    const status = activeStatus || 'ALL';
    const visibleOrders = this.data.feeOrders.filter((item) => {
      if (status === 'ALL') return true;
      return item.status === status;
    });
    this.setData({ activeStatus: status, visibleOrders });
  },

  async onPay(e) {
    const { id } = e.currentTarget.dataset;
    if (!id || this.data.payingId) return;

    this.setData({ payingId: id });
    try {
      await payOwnerFeeOrder(id);
      wx.showToast({ title: '\u7f34\u8d39\u6210\u529f', icon: 'success' });
      await this.loadData();
    } catch (error) {
      wx.showToast({ title: error.message || '\u7f34\u8d39\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ payingId: null });
    }
  }
});