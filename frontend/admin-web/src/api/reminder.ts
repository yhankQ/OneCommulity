import { request } from './http';
import type { PagedResponse, ReminderItem } from './types';

export function listReminders(params: {
  userId: number;
  unreadOnly?: boolean;
  page?: number;
  size?: number;
}): Promise<PagedResponse<ReminderItem>> {
  const query = new URLSearchParams();
  query.set('userId', String(params.userId));
  if (params.unreadOnly !== undefined) query.set('unreadOnly', String(params.unreadOnly));
  if (params.page !== undefined) query.set('page', String(params.page));
  if (params.size !== undefined) query.set('size', String(params.size));
  return request(`/reminders?${query.toString()}`);
}

export function getReminderUnreadCount(userId: number): Promise<{ userId: number; unreadCount: number }> {
  return request(`/reminders/unread-count?userId=${userId}`);
}

export function markReminderRead(userId: number, reminderIds?: number[]): Promise<{ readCount: number }> {
  return request(`/reminders/mark-read?userId=${userId}`, {
    method: 'POST',
    body: JSON.stringify({ reminderIds: reminderIds || [] }),
  });
}
