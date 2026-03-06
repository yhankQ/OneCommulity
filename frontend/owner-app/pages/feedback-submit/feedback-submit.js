const { ensureLogin } = require('../../utils/auth-guard');
const { createFeedback, fetchFeedbackTypeConfigs } = require('../../services/feedback');

function findLabel(options, value, fallback = '-') {
  const found = (options || []).find((item) => item.value === value);
  return found ? found.label : fallback;
}

Page({
  data: {
    form: {
      typeCode: 'COMPLAINT',
      subTypeCode: 'PROPERTY_SERVICE',
      title: '',
      contentText: '',
      locationText: '',
      expectedTimeCode: 'IN_24H',
      urgencyCode: 'NORMAL',
      anonymousFlag: false,
      confidentialFlag: false
    },
    typeOptions: [
      { label: '\u6295\u8bc9', value: 'COMPLAINT' },
      { label: '\u5efa\u8bae', value: 'SUGGESTION' },
      { label: '\u4e3e\u62a5', value: 'REPORT' },
      { label: '\u8868\u626c', value: 'PRAISE' }
    ],
    subTypeOptions: [
      { label: '\u566a\u97f3\u6270\u6c11', value: 'NOISE', typeCode: 'COMPLAINT' },
      { label: '\u8fdd\u89c4\u505c\u8f66', value: 'ILLEGAL_PARKING', typeCode: 'COMPLAINT' },
      { label: '\u7269\u4e1a\u670d\u52a1', value: 'PROPERTY_SERVICE', typeCode: 'COMPLAINT' },
      { label: '\u73af\u5883\u536b\u751f', value: 'HYGIENE', typeCode: 'COMPLAINT' },
      { label: '\u5b89\u5168\u9690\u60a3', value: 'SAFETY', typeCode: 'COMPLAINT' },
      { label: '\u8bbe\u65bd\u635f\u574f', value: 'FACILITY_DAMAGE', typeCode: 'COMPLAINT' },
      { label: '\u5176\u4ed6', value: 'OTHER', typeCode: 'COMPLAINT' }
    ],
    currentSubTypeOptions: [{ label: '\u7269\u4e1a\u670d\u52a1', value: 'PROPERTY_SERVICE', typeCode: 'COMPLAINT' }],
    expectedTimeOptions: [
      { label: '\u7acb\u5373\u5904\u7406', value: 'IMMEDIATE' },
      { label: '24\u5c0f\u65f6\u5185', value: 'IN_24H' },
      { label: '3\u5929\u5185', value: 'IN_3D' },
      { label: '1\u5468\u5185', value: 'IN_7D' }
    ],
    urgencyOptions: [
      { label: '\u666e\u901a', value: 'NORMAL' },
      { label: '\u7d27\u6025', value: 'URGENT' },
      { label: '\u975e\u5e38\u7d27\u6025', value: 'VERY_URGENT' }
    ],
    mediaUrls: [],
    submitting: false,
    typeLabel: '\u6295\u8bc9',
    subTypeLabel: '\u7269\u4e1a\u670d\u52a1',
    expectedTimeLabel: '24\u5c0f\u65f6\u5185',
    urgencyLabel: '\u666e\u901a'
  },

  onLoad() {
    if (!ensureLogin()) return;
    this.loadTypeConfigs();
    this.refreshLabels();
  },

  refreshLabels() {
    const { form, typeOptions, currentSubTypeOptions, expectedTimeOptions, urgencyOptions } = this.data;
    this.setData({
      typeLabel: findLabel(typeOptions, form.typeCode, '\u8bf7\u9009\u62e9\u7c7b\u578b'),
      subTypeLabel: findLabel(currentSubTypeOptions, form.subTypeCode, '\u8bf7\u9009\u62e9\u5b50\u5206\u7c7b'),
      expectedTimeLabel: findLabel(expectedTimeOptions, form.expectedTimeCode, '\u8bf7\u9009\u62e9\u5904\u7406\u65f6\u6548'),
      urgencyLabel: findLabel(urgencyOptions, form.urgencyCode, '\u8bf7\u9009\u62e9\u7d27\u6025\u7a0b\u5ea6')
    });
  },

  async loadTypeConfigs() {
    try {
      const rows = await fetchFeedbackTypeConfigs();
      if (!rows.length) return;

      const typeMap = new Map();
      const subTypeOptions = [];
      rows.forEach((item) => {
        if (!typeMap.has(item.typeCode)) {
          typeMap.set(item.typeCode, { label: this.renderTypeLabel(item.typeCode), value: item.typeCode });
        }
        subTypeOptions.push({
          label: item.subTypeName || item.subTypeCode,
          value: item.subTypeCode,
          typeCode: item.typeCode
        });
      });

      const typeOptions = Array.from(typeMap.values());
      const nextTypeCode = typeOptions[0]?.value || this.data.form.typeCode;
      const currentSubTypeOptions = subTypeOptions.filter((x) => x.typeCode === nextTypeCode);
      const nextSubTypeCode = currentSubTypeOptions[0]?.value || this.data.form.subTypeCode;

      this.setData({
        typeOptions,
        subTypeOptions,
        currentSubTypeOptions,
        'form.typeCode': nextTypeCode,
        'form.subTypeCode': nextSubTypeCode
      });
      this.refreshLabels();
    } catch (error) {
      // keep local default options
    }
  },

  renderTypeLabel(typeCode) {
    if (typeCode === 'COMPLAINT') return '\u6295\u8bc9';
    if (typeCode === 'SUGGESTION') return '\u5efa\u8bae';
    if (typeCode === 'REPORT') return '\u4e3e\u62a5';
    if (typeCode === 'PRAISE') return '\u8868\u626c';
    return typeCode;
  },

  onInput(e) {
    const { field } = e.currentTarget.dataset;
    this.setData({ [`form.${field}`]: e.detail.value || '' });
  },

  onPick(e) {
    const { field } = e.currentTarget.dataset;
    const index = Number(e.detail.value || 0);
    const optionsMap = {
      typeCode: this.data.typeOptions,
      subTypeCode: this.data.currentSubTypeOptions,
      expectedTimeCode: this.data.expectedTimeOptions,
      urgencyCode: this.data.urgencyOptions
    };
    const selected = (optionsMap[field] || [])[index];
    if (!selected) return;

    this.setData({ [`form.${field}`]: selected.value });

    if (field === 'typeCode') {
      const currentSubTypeOptions = this.data.subTypeOptions.filter((x) => x.typeCode === selected.value);
      const firstSub = currentSubTypeOptions[0]?.value || '';
      this.setData({
        currentSubTypeOptions,
        'form.subTypeCode': firstSub
      });
    }
    this.refreshLabels();
  },

  onCheck(e) {
    const { field } = e.currentTarget.dataset;
    this.setData({ [`form.${field}`]: e.detail.value.length > 0 });
  },

  async chooseMedia() {
    const remain = 6 - this.data.mediaUrls.length;
    if (remain <= 0) {
      wx.showToast({ title: '\u6700\u591a\u4e0a\u4f20 6 \u4e2a\u9644\u4ef6', icon: 'none' });
      return;
    }
    const { tempFilePaths = [] } = await wx.chooseMedia({
      count: remain,
      mediaType: ['image', 'video'],
      sourceType: ['album', 'camera']
    });
    this.setData({ mediaUrls: this.data.mediaUrls.concat(tempFilePaths) });
  },

  removeMedia(e) {
    const index = Number(e.currentTarget.dataset.index);
    const next = this.data.mediaUrls.slice();
    next.splice(index, 1);
    this.setData({ mediaUrls: next });
  },

  async onSubmit() {
    const { form, mediaUrls } = this.data;
    if (!form.title || !form.contentText) {
      wx.showToast({ title: '\u8bf7\u586b\u5199\u6807\u9898\u548c\u8be6\u7ec6\u63cf\u8ff0', icon: 'none' });
      return;
    }
    this.setData({ submitting: true });
    try {
      await createFeedback({ ...form, mediaUrls });
      wx.showToast({ title: '\u63d0\u4ea4\u6210\u529f', icon: 'success' });
      setTimeout(() => {
        wx.redirectTo({ url: '/pages/feedback-list/feedback-list' });
      }, 400);
    } catch (error) {
      wx.showToast({ title: error.message || '\u63d0\u4ea4\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ submitting: false });
    }
  }
});