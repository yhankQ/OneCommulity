import type { ApiResponse } from './types';

const API_BASE = '/api';
const SESSION_KEY = 'onecommunity_admin_session';

export async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const authToken = readToken();
  const response = await fetch(`${API_BASE}${path}`, {
    headers: {
      'Content-Type': 'application/json',
      ...(authToken ? { Authorization: `Bearer ${authToken}` } : {}),
      ...(init?.headers ?? {}),
    },
    ...init,
  });

  const body = (await response.json()) as ApiResponse<T>;
  if (!response.ok || !body.success) {
    throw new Error(body.message || `Request failed: ${response.status}`);
  }
  return body.data;
}

function readToken(): string | null {
  const raw = localStorage.getItem(SESSION_KEY);
  if (!raw) {
    return null;
  }
  try {
    const parsed = JSON.parse(raw) as { token?: string };
    return parsed.token ?? null;
  } catch {
    return null;
  }
}
