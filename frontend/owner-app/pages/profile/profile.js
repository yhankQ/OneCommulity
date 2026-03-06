const { ensureLogin } = require('../../utils/auth-guard');
const { fetchOwnerProfile, updateOwnerProfile, cancelOwnerAccount } = require('../../services/profile');

function buildRange(start, end, suffix) {
  const rows = [];
  for (let i = start; i <= end; i += 1) {
    rows.push(`${i}${suffix}`);
  }
  return rows;
}

const BUILDING_OPTIONS = buildRange(1, 30, '\u680b');
const UNIT_OPTIONS = buildRange(1, 12, '\u5355\u5143');

function parseBuildingText(text) {
  const value = String(text || '').trim();
  if (!value) {
    return { buildingIndex: 0, unitIndex: 0, roomNo: '' };
  }

  const match = value.match(/(\d+)\s*\u680b[-\s]*(\d+)\s*\u5355\u5143[-\s]*([A-Za-z0-9\-]+)/);
  if (!match) {
    return { buildingIndex: 0, unitIndex: 0, roomNo: '' };
  }

  const building = Number(match[1]);
  const unit = Number(match[2]);
  const roomNo = String(match[3] || '').replace(/\s+/g, '').slice(0, 8);
  return {
    buildingIndex: Math.max(0, Math.min(BUILDING_OPTIONS.length - 1, building - 1)),
    unitIndex: Math.max(0, Math.min(UNIT_OPTIONS.length - 1, unit - 1)),
    roomNo
  };
}

function composeBuildingText(buildingIndex, unitIndex, roomNo) {
  const building = BUILDING_OPTIONS[buildingIndex] || BUILDING_OPTIONS[0];
  const unit = UNIT_OPTIONS[unitIndex] || UNIT_OPTIONS[0];
  return `${building}-${unit}-${roomNo}`;
}

function hasBoundBuilding(text) {
  return !!parseBuildingText(text).roomNo;
}

function confirmModal(options) {
  return new Promise((resolve) => {
    wx.showModal({
      ...options,
      success: (res) => resolve(!!res.confirm),
      fail: () => resolve(false)
    });
  });
}

Page({
  data: {
    isLoggedIn: false,
    saving: false,
    canceling: false,
    hasBoundBuilding: false,
    showBuildingEditor: true,
    buildingOptions: BUILDING_OPTIONS,
    unitOptions: UNIT_OPTIONS,
    buildingIndex: 0,
    unitIndex: 0,
    roomNo: '',
    profile: {
      name: '\u672a\u767b\u5f55',
      building: '-',
      phone: '-'
    },
    links: [
      { title: '\u8f66\u8f86\u4e2d\u5fc3', subtitle: '\u8f66\u8f86\u767b\u8bb0\u4e0e\u505c\u8f66\u7f34\u8d39', path: '/pages/vehicle-center/vehicle-center' },
      { title: '\u8bbf\u5ba2\u901a\u884c', subtitle: '\u8bbf\u5ba2\u4e8c\u7ef4\u7801\u4e0e\u6388\u6743\u8bb0\u5f55', path: '/pages/visitor-access/visitor-access' },
      { title: '\u5728\u7ebf\u5ba2\u670d', subtitle: '\u5728\u7ebf\u63d0\u4ea4\u54a8\u8be2\u4e0e\u670d\u52a1\u8bf7\u6c42', path: '/pages/online-support/online-support' }
    ]
  },

  async onShow() {
    const app = getApp();
    const session = app.globalData.session;
    if (!session) {
      this.setData({ isLoggedIn: false });
      ensureLogin();
      return;
    }

    this.setData({
      isLoggedIn: true,
      profile: app.globalData.profile
    });

    try {
      const profile = await fetchOwnerProfile();
      if (!profile) return;

      const merged = {
        name: profile.name || app.globalData.profile.name || '\u4e1a\u4e3b\u7528\u6237',
        building: profile.building || profile.buildings || '-',
        phone: profile.mobile || app.globalData.profile.phone || '-'
      };
      const parsed = parseBuildingText(merged.building);
      const bound = hasBoundBuilding(merged.building);

      app.globalData.profile = merged;
      app.setSession({
        ...(app.globalData.session || {}),
        name: merged.name,
        building: merged.building,
        phone: merged.phone
      });

      this.setData({
        profile: merged,
        buildingIndex: parsed.buildingIndex,
        unitIndex: parsed.unitIndex,
        roomNo: parsed.roomNo,
        hasBoundBuilding: bound,
        showBuildingEditor: !bound
      });
    } catch (error) {
      wx.showToast({ title: error.message || '\u8d44\u6599\u540c\u6b65\u5931\u8d25', icon: 'none' });
    }
  },

  goLogin() {
    wx.navigateTo({ url: '/pages/login/login' });
  },

  logout() {
    const app = getApp();
    app.clearSession();
    wx.showToast({ title: '\u5df2\u9000\u51fa\u767b\u5f55', icon: 'success' });
    setTimeout(() => {
      wx.reLaunch({ url: '/pages/login/login' });
    }, 300);
  },

  onLinkTap(e) {
    const { path } = e.currentTarget.dataset;
    if (!path) {
      wx.showToast({ title: '\u9875\u9762\u672a\u914d\u7f6e', icon: 'none' });
      return;
    }
    wx.navigateTo({ url: path });
  },

  onEditBuilding() {
    this.setData({ showBuildingEditor: true });
  },

  onCancelEditBuilding() {
    const parsed = parseBuildingText(this.data.profile.building);
    this.setData({
      buildingIndex: parsed.buildingIndex,
      unitIndex: parsed.unitIndex,
      roomNo: parsed.roomNo,
      showBuildingEditor: false
    });
  },

  onBuildingChange(e) {
    this.setData({ buildingIndex: Number(e.detail.value || 0) });
  },

  onUnitChange(e) {
    this.setData({ unitIndex: Number(e.detail.value || 0) });
  },

  onRoomInput(e) {
    const value = String(e.detail.value || '').replace(/[^A-Za-z0-9\-]/g, '').slice(0, 8);
    this.setData({ roomNo: value.toUpperCase() });
  },

  async saveBuilding() {
    const { saving, isLoggedIn, profile, buildingIndex, unitIndex, roomNo } = this.data;
    if (!isLoggedIn || saving) return;

    if (!roomNo) {
      wx.showToast({ title: '\u8bf7\u586b\u5199\u623f\u53f7', icon: 'none' });
      return;
    }

    const buildings = composeBuildingText(buildingIndex, unitIndex, roomNo);
    this.setData({ saving: true });

    try {
      const res = await updateOwnerProfile({
        name: profile.name,
        buildings
      });

      const app = getApp();
      const merged = {
        name: res?.name || profile.name,
        building: res?.building || res?.buildings || buildings,
        phone: res?.mobile || profile.phone
      };

      app.globalData.profile = merged;
      app.setSession({
        ...(app.globalData.session || {}),
        name: merged.name,
        building: merged.building,
        phone: merged.phone
      });

      this.setData({
        profile: merged,
        hasBoundBuilding: hasBoundBuilding(merged.building),
        showBuildingEditor: false
      });
      wx.showToast({ title: '\u697c\u680b\u4fe1\u606f\u5df2\u4fdd\u5b58', icon: 'success' });
    } catch (error) {
      wx.showToast({ title: error.message || '\u4fdd\u5b58\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ saving: false });
    }
  },

  async onCancelAccount() {
    if (!this.data.isLoggedIn || this.data.canceling) return;

    const firstConfirm = await confirmModal({
      title: '\u6ce8\u9500\u8d26\u53f7',
      content: '\u6ce8\u9500\u540e\u5c06\u5220\u9664\u4f60\u5728\u540e\u53f0\u7684\u8d26\u53f7\u53ca\u5173\u8054\u6570\u636e\uff0c\u4e14\u65e0\u6cd5\u6062\u590d\u3002\u662f\u5426\u7ee7\u7eed\uff1f',
      confirmText: '\u7ee7\u7eed\u6ce8\u9500',
      confirmColor: '#d74b3f',
      cancelText: '\u518d\u60f3\u60f3'
    });
    if (!firstConfirm) return;

    const secondConfirm = await confirmModal({
      title: '\u6700\u7ec8\u786e\u8ba4',
      content: '\u8bf7\u786e\u8ba4\uff1a\u4f60\u8981\u6c38\u4e45\u6ce8\u9500\u5f53\u524d\u4e1a\u4e3b\u8d26\u53f7\u3002',
      confirmText: '\u786e\u8ba4\u6ce8\u9500',
      confirmColor: '#d74b3f',
      cancelText: '\u53d6\u6d88'
    });
    if (!secondConfirm) return;

    this.setData({ canceling: true });
    wx.showLoading({ title: '\u6b63\u5728\u6ce8\u9500' });
    try {
      await cancelOwnerAccount();
      const app = getApp();
      app.clearSession();
      wx.hideLoading();
      wx.showToast({ title: '\u8d26\u53f7\u5df2\u6ce8\u9500', icon: 'success' });
      setTimeout(() => {
        wx.reLaunch({ url: '/pages/login/login' });
      }, 300);
    } catch (error) {
      wx.hideLoading();
      wx.showToast({ title: error.message || '\u6ce8\u9500\u5931\u8d25', icon: 'none' });
    } finally {
      this.setData({ canceling: false });
    }
  }
});
