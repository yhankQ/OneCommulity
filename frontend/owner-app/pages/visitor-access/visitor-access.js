const { ensureLogin } = require('../../utils/auth-guard');
const {
  registerOwnerVisitorVehicle,
  fetchOwnerParkingRecords,
  fetchOwnerVisitorRecords
} = require('../../services/vehicle');

const DURATION_OPTIONS = [
  { label: '2\u5c0f\u65f6', value: 2 },
  { label: '4\u5c0f\u65f6', value: 4 },
  { label: '12\u5c0f\u65f6', value: 12 },
  { label: '24\u5c0f\u65f6', value: 24 }
];

function formatTime(text) {
  if (!text) return '-';
  return String(text).replace('T', ' ').slice(0, 16);
}

function formatAmount(value) {
  const num = Number(value);
  if (!Number.isFinite(num)) return '0.00';
  return num.toFixed(2);
}

function plusHours(date, hours) {
  return new Date(date.getTime() + hours * 60 * 60 * 1000);
}

function visitorStatusText(status) {
  const code = String(status || '').toUpperCase();
  const map = {
    PENDING: '\u5f85\u5ba1\u6838',
    APPROVED: '\u5df2\u901a\u8fc7',
    REJECTED: '\u5df2\u9a73\u56de'
  };
  return map[code] || (status || '-');
}

Page({
  data: {
    submitting: false,
    loading: false,
    form: {
      plateNo: '',
      noteText: ''
    },
    durationIndex: 1,
    durationOptions: DURATION_OPTIONS,
    records: [],
    showVisitorFallback: false
  },

  onShow() {
    if (!ensureLogin()) return;
    this.loadRecords();
  },

  onPullDownRefresh() {
    this.loadRecords().finally(() => wx.stopPullDownRefresh());
  },

  async loadRecords() {
    this.setData({ loading: true });
    try {
      const [parkingRows, visitorRows] = await Promise.all([
        fetchOwnerParkingRecords(),
        fetchOwnerVisitorRecords()
      ]);

      const parkingRecords = (parkingRows || []).slice(0, 20).map((item) => ({
        id: `parking-${item.id}`,
        plateNo: item.plateNo || '-',
        spaceCode: item.spaceCode || item.spaceId || '-',
        entryAtText: formatTime(item.entryAt),
        exitAtText: formatTime(item.exitAt),
        feeAmountText: formatAmount(item.feeAmount),
        payStatus: item.payStatus || 'UNPAID',
        sourceType: 'PARKING'
      }));

      if (parkingRecords.length > 0) {
        this.setData({ records: parkingRecords, showVisitorFallback: false });
        return;
      }

      const visitorRecords = (visitorRows || []).slice(0, 20).map((item) => ({
        id: `visitor-${item.id}`,
        plateNo: item.plateNo || '-',
        spaceCode: item.spaceId || '-',
        entryAtText: formatTime(item.reserveStartAt),
        exitAtText: formatTime(item.reserveEndAt),
        feeAmountText: '0.00',
        payStatus: item.status === 'APPROVED' ? 'PAID' : 'UNPAID',
        sourceType: 'VISITOR',
        statusText: visitorStatusText(item.status),
        noteText: item.noteText || ''
      }));

      this.setData({
        records: visitorRecords,
        showVisitorFallback: visitorRecords.length > 0
      });
    } catch (error) {
      wx.showToast({ title: error.message || '\u52a0\u8f7d\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ loading: false });
    }
  },

  onInput(e) {
    const { field } = e.currentTarget.dataset;
    const value = e.detail.value || '';
    this.setData({ [`form.${field}`]: value });
  },

  onDurationChange(e) {
    this.setData({ durationIndex: Number(e.detail.value || 0) });
  },

  async onSubmit() {
    const plateNo = (this.data.form.plateNo || '').trim().toUpperCase();
    if (!plateNo) {
      wx.showToast({ title: '\u8bf7\u8f93\u5165\u8bbf\u5ba2\u8f66\u724c', icon: 'none' });
      return;
    }

    const now = new Date();
    const selected = this.data.durationOptions[this.data.durationIndex] || this.data.durationOptions[0];
    const endAt = plusHours(now, selected.value);

    this.setData({ submitting: true });
    try {
      await registerOwnerVisitorVehicle({
        plateNo,
        noteText: (this.data.form.noteText || '').trim(),
        reserveStartAt: now.toISOString(),
        reserveEndAt: endAt.toISOString()
      });
      wx.showToast({ title: '\u767b\u8bb0\u6210\u529f', icon: 'success' });
      this.setData({
        'form.plateNo': '',
        'form.noteText': ''
      });
      await this.loadRecords();
    } catch (error) {
      wx.showToast({ title: error.message || '\u767b\u8bb0\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ submitting: false });
    }
  }
});