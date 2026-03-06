import type { AdminLoginPayload } from './api/types';

const SESSION_KEY = 'onecommunity_admin_session';

export interface AdminSession {
  token: string;
  refreshToken?: string;
  expiresAt?: number | null;
  userId: number;
  name: string;
  role: string;
}

export function writeSession(session: AdminSession): void {
  localStorage.setItem(SESSION_KEY, JSON.stringify(session));
}

export function saveSession(payload: AdminLoginPayload): void {
  const session: AdminSession = {
    token: payload.token,
    refreshToken: payload.refreshToken || '',
    expiresAt: payload.expiresIn ? Date.now() + Number(payload.expiresIn) * 1000 : null,
    userId: payload.userId,
    name: payload.name,
    role: payload.role,
  };
  writeSession(session);
}

export function readSession(): AdminSession | null {
  const raw = localStorage.getItem(SESSION_KEY);
  if (!raw) {
    return null;
  }
  try {
    return JSON.parse(raw) as AdminSession;
  } catch {
    localStorage.removeItem(SESSION_KEY);
    return null;
  }
}

export function clearSession(): void {
  localStorage.removeItem(SESSION_KEY);
}
