const SESSION_KEY = 'onecommunity_staff_session';

function readSession() {
  try {
    return wx.getStorageSync(SESSION_KEY) || null;
  } catch (e) {
    return null;
  }
}

function saveSession(session) {
  wx.setStorageSync(SESSION_KEY, session || null);
}

function clearSession() {
  wx.removeStorageSync(SESSION_KEY);
}

module.exports = { readSession, saveSession, clearSession };
