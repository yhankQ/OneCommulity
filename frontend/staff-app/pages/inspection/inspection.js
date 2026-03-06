const { ensureLogin } = require('../../utils/auth-guard');
const { getTodayInspectionTasks, punch } = require('../../services/profile');
const { addProcessLog, uploadWorkOrderImage } = require('../../services/workorder');

function taskStatusText(status) {
  const code = String(status || '').toUpperCase();
  const map = {
    PUBLISHED: '已发布',
    DRAFT: '草稿',
    LOCKED: '已锁定',
    DONE: '已完成'
  };
  return map[code] || status || '-';
}

Page({
  data: {
    tasks: [],
    abnormalText: '',
    abnormalImages: []
  },

  async onShow() {
    if (!ensureLogin()) return;
    await this.loadTasks();
  },

  async loadTasks() {
    try {
      const tasks = await getTodayInspectionTasks();
      const normalized = (tasks || []).map((item) => ({
        ...item,
        statusText: taskStatusText(item.status)
      }));
      this.setData({ tasks: normalized });
    } catch (error) {
      wx.showToast({ title: error.message || '加载失败', icon: 'none' });
    }
  },

  onAbnormalInput(e) { this.setData({ abnormalText: e.detail.value }); },

  async uploadAbnormalPhoto() {
    try {
      const choose = await wx.chooseMedia({ count: 3, mediaType: ['image'], sourceType: ['camera', 'album'] });
      const tempFiles = choose.tempFiles || [];
      if (!tempFiles.length) return;
      const uploadedUrls = [];
      for (const file of tempFiles) {
        const filePath = file?.tempFilePath;
        if (!filePath) continue;
        const uploaded = await uploadWorkOrderImage(filePath);
        if (uploaded?.url) uploadedUrls.push(uploaded.url);
      }
      this.setData({ abnormalImages: [...this.data.abnormalImages, ...uploadedUrls].slice(0, 6) });
      wx.showToast({ title: '上传成功', icon: 'success' });
    } catch (error) {
      wx.showToast({ title: '上传失败', icon: 'none' });
    }
  },

  async checkIn() {
    try {
      await punch('CHECK_IN', '小程序定位');
      wx.showToast({ title: '签到成功', icon: 'success' });
    } catch (error) {
      wx.showToast({ title: error.message || '签到失败', icon: 'none' });
    }
  },

  async checkOut() {
    try {
      await punch('CHECK_OUT', '小程序定位');
      wx.showToast({ title: '签退成功', icon: 'success' });
    } catch (error) {
      wx.showToast({ title: error.message || '签退失败', icon: 'none' });
    }
  },

  async reportAbnormal() {
    const text = String(this.data.abnormalText || '').trim();
    const images = this.data.abnormalImages || [];
    if (!text && !images.length) {
      wx.showToast({ title: '请填写异常说明或上传图片', icon: 'none' });
      return;
    }
    try {
      const task = this.data.tasks[0];
      if (!task?.sourceWorkOrderId) {
        wx.showToast({ title: '当前任务未关联工单，请先在管理端安排巡检任务', icon: 'none' });
        return;
      }
      await addProcessLog(task.sourceWorkOrderId, {
        contentText: text || '巡检异常图片上报',
        mediaUrls: images
      });
      wx.showToast({ title: '已上报', icon: 'success' });
      this.setData({ abnormalText: '', abnormalImages: [] });
    } catch (error) {
      wx.showToast({ title: error.message || '上报失败', icon: 'none' });
    }
  }
});
