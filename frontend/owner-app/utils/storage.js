const SESSION_KEY = 'owner_session_v1';

function readSession() {
  try {
    return wx.getStorageSync(SESSION_KEY) || null;
  } catch (error) {
    return null;
  }
}

function saveSession(session) {
  wx.setStorageSync(SESSION_KEY, session);
}

function clearSession() {
  wx.removeStorageSync(SESSION_KEY);
}

module.exports = {
  readSession,
  saveSession,
  clearSession
};
