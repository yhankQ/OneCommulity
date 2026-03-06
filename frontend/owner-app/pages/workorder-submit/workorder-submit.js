const { submitWorkOrder, uploadWorkOrderImage } = require('../../services/workorder');
const { ensureLogin } = require('../../utils/auth-guard');

const CATEGORY_OPTIONS = [
  { label: '报修', value: 'REPAIR' },
  { label: '咨询', value: 'CONSULT' },
  { label: '其他', value: 'OTHER' }
];

Page({
  data: {
    categoryOptions: CATEGORY_OPTIONS,
    categoryIndex: 0,
    locationText: '',
    contentText: '',
    images: [],
    submitting: false
  },

  onShow() {
    ensureLogin();
  },

  onCategoryChange(e) {
    this.setData({ categoryIndex: Number(e.detail.value) });
  },

  onLocationInput(e) {
    this.setData({ locationText: String(e.detail.value || '').trimStart() });
  },

  onContentInput(e) {
    this.setData({ contentText: String(e.detail.value || '').trimStart() });
  },

  chooseImages() {
    const remain = 3 - this.data.images.length;
    if (remain <= 0) {
      wx.showToast({ title: '最多上传 3 张图片', icon: 'none' });
      return;
    }

    wx.chooseMedia({
      count: remain,
      mediaType: ['image'],
      sourceType: ['album', 'camera'],
      success: (res) => {
        const files = Array.isArray(res.tempFiles) ? res.tempFiles : [];
        const selected = files
          .map((item) => ({ tempFilePath: item.tempFilePath }))
          .filter((item) => !!item.tempFilePath);
        this.setData({ images: [...this.data.images, ...selected] });
      }
    });
  },

  removeImage(e) {
    const index = Number(e.currentTarget.dataset.index);
    const next = this.data.images.filter((_, i) => i !== index);
    this.setData({ images: next });
  },

  previewImage(e) {
    const index = Number(e.currentTarget.dataset.index);
    const urls = this.data.images.map((item) => item.tempFilePath);
    if (!urls.length) return;
    wx.previewImage({ current: urls[index], urls });
  },

  async submit() {
    const { categoryOptions, categoryIndex, locationText, contentText, images, submitting } = this.data;
    if (submitting) return;

    if (!locationText) {
      wx.showToast({ title: '请填写报修位置', icon: 'none' });
      return;
    }
    if (!contentText || contentText.length < 10) {
      wx.showToast({ title: '问题描述至少 10 个字', icon: 'none' });
      return;
    }
    if (!images.length) {
      wx.showToast({ title: '请至少上传 1 张现场图', icon: 'none' });
      return;
    }

    this.setData({ submitting: true });
    wx.showLoading({ title: '提交中' });
    try {
      const uploaded = await Promise.all(images.map((item) => uploadWorkOrderImage(item.tempFilePath)));
      const imageUrls = uploaded.map((item) => item.url).filter(Boolean);
      const attachmentIds = uploaded
        .map((item) => Number(item.attachmentId))
        .filter((id) => Number.isInteger(id) && id > 0);

      await submitWorkOrder({
        category: categoryOptions[categoryIndex].value,
        locationText,
        contentText,
        imageUrls,
        attachmentIds
      });

      wx.hideLoading();
      wx.showToast({ title: '提交成功', icon: 'success' });
      setTimeout(() => {
        wx.switchTab({ url: '/pages/workorder-list/workorder-list' });
      }, 500);
    } catch (err) {
      wx.hideLoading();
      wx.showToast({ title: err.message || '提交失败', icon: 'none' });
    } finally {
      this.setData({ submitting: false });
    }
  }
});