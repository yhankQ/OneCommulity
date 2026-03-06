import { request } from './http';
import type { ImSession, ImMessage, ImUnreadCount, ImNotification } from './types';

export function createImSession(workOrderId: number): Promise<ImSession> {
  return request(`/im/sessions/by-work-order/${workOrderId}`, {
    method: 'POST',
  });
}

export function getImSessionByWorkOrder(workOrderId: number): Promise<ImSession | null> {
  return request(`/im/sessions/by-work-order/${workOrderId}`);
}

export function getImMessages(
  sessionId: number,
): Promise<ImMessage[]> {
  return request(`/im/sessions/${sessionId}/messages`);
}

export function sendImMessage(
  sessionId: number,
  payload: { senderId: number; msgType: string; content: string },
): Promise<ImMessage> {
  return request(`/im/sessions/${sessionId}/messages`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function getImUnreadCount(sessionId: number, userId: number): Promise<ImUnreadCount> {
  return request(`/im/sessions/${sessionId}/unread-count?userId=${userId}`);
}

export function markImRead(sessionId: number, payload: { userId: number }): Promise<void> {
  return request(`/im/sessions/${sessionId}/mark-read`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function getImNotifications(params?: {
  userId: number;
}): Promise<ImNotification[]> {
  const query = new URLSearchParams();
  if (params?.userId !== undefined) query.set('userId', String(params.userId));
  const suffix = query.toString();
  return request(`/im/notifications${suffix ? `?${suffix}` : ''}`);
}
