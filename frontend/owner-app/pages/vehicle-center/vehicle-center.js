const { ensureLogin } = require('../../utils/auth-guard');
const {
  fetchOwnerVehicles,
  createOwnerVehicle,
  updateOwnerVehicle,
  uploadOwnerVehiclePhoto,
  deleteOwnerVehicle,
  unbindOwnerVehicle,
  fetchOwnerFeeOrders,
  fetchOwnerSpaces,
  payOwnerFeeOrder
} = require('../../services/vehicle');

function normalizePlate(value) {
  return String(value || '')
    .toUpperCase()
    .replace(/\s+/g, '')
    .replace(/[^A-Z0-9\u4E00-\u9FA5]/g, '')
    .slice(0, 8);
}

function isValidPlate(value) {
  const plate = normalizePlate(value);
  return /^[\u4E00-\u9FA5][A-Z][A-Z0-9]{5,6}$/.test(plate);
}

function formatTime(value) {
  if (!value) return '-';
  return String(value).replace('T', ' ').slice(0, 19);
}

Page({
  data: {
    vehicles: [],
    spaces: [],
    feeOrders: [],
    pendingCount: 0,
    approvedCount: 0,
    statusTextMap: {
      PENDING: '\u5f85\u5ba1\u6838',
      PENDING_MATERIAL: '\u5f85\u8865\u5145\u6750\u6599',
      APPROVED: '\u5df2\u901a\u8fc7',
      REJECTED: '\u5df2\u9a73\u56de'
    },
    spaceStatusTextMap: {
      VACANT: '\u7a7a\u7f6e',
      OCCUPIED: '\u5df2\u5360\u7528',
      RESERVED: '\u5df2\u9884\u7ea6'
    },
    editorVisible: false,
    saving: false,
    uploadingPhoto: false,
    form: {
      id: null,
      plateNo: '',
      brand: '',
      model: '',
      color: '',
      houseNo: '',
      photoUrl: ''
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
    try {
      const [vehicles, feeOrders, spaces] = await Promise.all([fetchOwnerVehicles(), fetchOwnerFeeOrders(), fetchOwnerSpaces()]);
      const list = vehicles || [];
      const spaceList = (spaces || []).map((item) => ({
        ...item,
        expireAtText: formatTime(item.expireAt),
        statusText: this.data.spaceStatusTextMap[item.status] || item.status || '-'
      }));
      const spaceById = new Map(spaceList.map((item) => [Number(item.id), item]));
      const normalizedVehicles = list.map((item) => {
        const boundSpace = item.boundSpaceId ? spaceById.get(Number(item.boundSpaceId)) : null;
        return {
          ...item,
          boundSpaceCode: boundSpace?.spaceCode || (item.boundSpaceId ? `#${item.boundSpaceId}` : '')
        };
      });
      this.setData({
        vehicles: normalizedVehicles,
        spaces: spaceList,
        feeOrders: feeOrders || [],
        pendingCount: normalizedVehicles.filter((item) => item.status === 'PENDING' || item.status === 'PENDING_MATERIAL').length,
        approvedCount: normalizedVehicles.filter((item) => item.status === 'APPROVED').length
      });
    } catch (error) {
      wx.showToast({ title: error.message || '\u52a0\u8f7d\u5931\u8d25', icon: 'none' });
    }
  },

  openCreate() {
    this.setData({
      editorVisible: true,
      form: {
        id: null,
        plateNo: '',
        brand: '',
        model: '',
        color: '',
        houseNo: '',
        photoUrl: ''
      }
    });
  },

  openEdit(e) {
    const { id } = e.currentTarget.dataset;
    const vehicle = this.data.vehicles.find((item) => item.id === id);
    if (!vehicle) return;
    this.setData({
      editorVisible: true,
      form: {
        id: vehicle.id,
        plateNo: vehicle.plateNo || '',
        brand: vehicle.brand || '',
        model: vehicle.model || '',
        color: vehicle.color || '',
        houseNo: vehicle.houseNo || '',
        photoUrl: vehicle.photoUrl || ''
      }
    });
  },

  closeEditor() {
    this.setData({ editorVisible: false });
  },

  onFieldInput(e) {
    const field = e.currentTarget.dataset.field;
    const value = e.detail.value || '';
    const next = { ...this.data.form };
    if (field === 'plateNo') {
      next.plateNo = normalizePlate(value);
    } else {
      next[field] = value.trimStart();
    }
    this.setData({ form: next });
  },

  onPlateBlur() {
    const plateNo = normalizePlate(this.data.form.plateNo);
    this.setData({ form: { ...this.data.form, plateNo } });
  },

  async choosePhoto() {
    if (this.data.uploadingPhoto) return;
    try {
      const choose = await wx.chooseMedia({
        count: 1,
        mediaType: ['image'],
        sourceType: ['album', 'camera']
      });
      const filePath = choose.tempFiles?.[0]?.tempFilePath;
      if (!filePath) return;
      this.setData({ uploadingPhoto: true });
      const url = await uploadOwnerVehiclePhoto(filePath);
      this.setData({ form: { ...this.data.form, photoUrl: url } });
      wx.showToast({ title: '\u56fe\u7247\u4e0a\u4f20\u6210\u529f', icon: 'success' });
    } catch (error) {
      wx.showToast({ title: error.message || '\u56fe\u7247\u4e0a\u4f20\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ uploadingPhoto: false });
    }
  },

  async submitVehicle() {
    const { form, saving } = this.data;
    if (saving) return;

    const plateNo = normalizePlate(form.plateNo);
    if (!isValidPlate(plateNo)) {
      wx.showToast({ title: '\u8bf7\u586b\u5199\u6b63\u786e\u8f66\u724c\u53f7', icon: 'none' });
      return;
    }
    if (!form.photoUrl) {
      wx.showToast({ title: '\u8bf7\u5148\u4e0a\u4f20\u8f66\u8f86\u56fe\u7247', icon: 'none' });
      return;
    }

    this.setData({ saving: true });
    try {
      if (form.id) {
        await updateOwnerVehicle(form.id, {
          brand: form.brand || '',
          model: form.model || '',
          color: form.color || '',
          houseNo: form.houseNo || '',
          photoUrl: form.photoUrl
        });
      } else {
        await createOwnerVehicle({
          plateNo,
          brand: form.brand || '',
          model: form.model || '',
          color: form.color || '',
          houseNo: form.houseNo || '',
          photoUrl: form.photoUrl
        });
      }
      wx.showToast({ title: '\u4fdd\u5b58\u6210\u529f', icon: 'success' });
      this.setData({ editorVisible: false });
      await this.loadData();
    } catch (error) {
      wx.showToast({ title: error.message || '\u4fdd\u5b58\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ saving: false });
    }
  },

  remove(e) {
    const { id } = e.currentTarget.dataset;
    wx.showModal({
      title: '\u786e\u8ba4\u5220\u9664',
      content: '\u5220\u9664\u540e\u4e0d\u53ef\u6062\u590d\uff0c\u662f\u5426\u7ee7\u7eed\uff1f',
      success: async (res) => {
        if (!res.confirm) return;
        try {
          await deleteOwnerVehicle(id);
          wx.showToast({ title: '\u5220\u9664\u6210\u529f', icon: 'success' });
          await this.loadData();
        } catch (error) {
          wx.showToast({ title: error.message || '\u5220\u9664\u5931\u8d25', icon: 'none' });
        }
      }
    });
  },

  unbind(e) {
    const { id } = e.currentTarget.dataset;
    wx.showModal({
      title: '\u786e\u8ba4\u89e3\u7ed1',
      content: '\u662f\u5426\u89e3\u9664\u8f66\u8f86\u4e0e\u8f66\u4f4d\u7ed1\u5b9a\u5173\u7cfb\uff1f',
      success: async (res) => {
        if (!res.confirm) return;
        try {
          await unbindOwnerVehicle(id);
          wx.showToast({ title: '\u89e3\u7ed1\u6210\u529f', icon: 'success' });
          await this.loadData();
        } catch (error) {
          wx.showToast({ title: error.message || '\u89e3\u7ed1\u5931\u8d25', icon: 'none' });
        }
      }
    });
  },

  async payOrder(e) {
    const { id } = e.currentTarget.dataset;
    try {
      await payOwnerFeeOrder(id);
      wx.showToast({ title: '\u7f34\u8d39\u6210\u529f', icon: 'success' });
      await this.loadData();
    } catch (error) {
      wx.showToast({ title: error.message || '\u7f34\u8d39\u5931\u8d25', icon: 'none' });
    }
  }
});