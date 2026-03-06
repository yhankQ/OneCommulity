const { ensureLogin } = require('../../utils/auth-guard');
const { submitLeave } = require('../../services/profile');

const LEAVE_TYPES = [
  { code: 'PERSONAL', label: '事假' },
  { code: 'SICK', label: '病假' },
  { code: 'ANNUAL', label: '年假' }
];

function pad2(value) {
  return String(value).padStart(2, '0');
}

function nowDateTime() {
  const now = new Date();
  const y = now.getFullYear();
  const m = pad2(now.getMonth() + 1);
  const d = pad2(now.getDate());
  const h = pad2(now.getHours());
  const mm = pad2(now.getMinutes());
  return { date: `${y}-${m}-${d}`, time: `${h}:${mm}` };
}

function plusOneHourDateTime() {
  const next = new Date(Date.now() + 60 * 60 * 1000);
  const y = next.getFullYear();
  const m = pad2(next.getMonth() + 1);
  const d = pad2(next.getDate());
  const h = pad2(next.getHours());
  const mm = pad2(next.getMinutes());
  return { date: `${y}-${m}-${d}`, time: `${h}:${mm}` };
}

function toTimestamp(dateText, timeText) {
  return new Date(`${dateText}T${timeText}:00`).getTime();
}

function toApiInstant(dateText, timeText) {
  return `${dateText}T${timeText}:00+08:00`;
}

Page({
  data: {
    typeOptions: LEAVE_TYPES,
    typeIndex: 0,
    startDate: nowDateTime().date,
    startTime: nowDateTime().time,
    endDate: plusOneHourDateTime().date,
    endTime: plusOneHourDateTime().time,
    reasonText: ''
  },

  onShow() { ensureLogin(); },
  onTypeChange(e) { this.setData({ typeIndex: Number(e.detail.value) || 0 }); },
  onStartDateChange(e) { this.setData({ startDate: e.detail.value }); },
  onStartTimeChange(e) { this.setData({ startTime: e.detail.value }); },
  onEndDateChange(e) { this.setData({ endDate: e.detail.value }); },
  onEndTimeChange(e) { this.setData({ endTime: e.detail.value }); },
  onReasonInput(e) { this.setData({ reasonText: e.detail.value }); },

  async submit() {
    const { typeOptions, typeIndex, startDate, startTime, endDate, endTime, reasonText } = this.data;
    if (!startDate || !startTime || !endDate || !endTime) {
      wx.showToast({ title: '请选择起止日期和时间', icon: 'none' });
      return;
    }
    if (toTimestamp(startDate, startTime) >= toTimestamp(endDate, endTime)) {
      wx.showToast({ title: '结束时间必须晚于开始时间', icon: 'none' });
      return;
    }
    try {
      await submitLeave({
        leaveType: typeOptions[typeIndex].code,
        startAt: toApiInstant(startDate, startTime),
        endAt: toApiInstant(endDate, endTime),
        reasonText
      });
      wx.showToast({ title: '提交成功', icon: 'success' });
      setTimeout(() => wx.navigateBack(), 300);
    } catch (error) {
      wx.showToast({ title: error.message || '提交失败', icon: 'none' });
    }
  }
});
