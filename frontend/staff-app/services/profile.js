const { request } = require('../utils/request');

function getUserId() {
  const app = getApp();
  return app.globalData.session?.userId || 0;
}

function todayText() {
  const now = new Date();
  const m = `${now.getMonth() + 1}`.padStart(2, '0');
  const d = `${now.getDate()}`.padStart(2, '0');
  return `${now.getFullYear()}-${m}-${d}`;
}

async function getTodayInspectionTasks() {
  const staffId = getUserId();
  const day = todayText();
  return request({
    url: '/admin/scheduling/calendar',
    data: { from: day, to: day, staffId }
  });
}

async function punch(type, location) {
  return request({
    url: '/admin/scheduling/attendance/punch',
    method: 'POST',
    data: {
      staffId: getUserId(),
      attendanceDate: todayText(),
      type,
      location: location || ''
    }
  });
}

async function submitLeave(payload) {
  return request({
    url: '/admin/scheduling/leave-requests',
    method: 'POST',
    data: {
      staffId: getUserId(),
      leaveType: payload.leaveType,
      startAt: payload.startAt,
      endAt: payload.endAt,
      reasonText: payload.reasonText || ''
    }
  });
}

async function listReminders() {
  return request({
    url: '/reminders',
    data: {
      userId: getUserId(),
      unreadOnly: true,
      page: 0,
      size: 20
    }
  });
}

async function markReminderRead(reminderIds) {
  return request({
    url: `/reminders/mark-read?userId=${getUserId()}`,
    method: 'POST',
    data: {
      reminderIds: reminderIds || []
    }
  });
}

module.exports = { getTodayInspectionTasks, punch, submitLeave, listReminders, markReminderRead };
