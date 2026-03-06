import type { ApiResponse } from './types';

const API_BASE = '/api';
const SESSION_KEY = 'onecommunity_admin_session';
let refreshingPromise: Promise<boolean> | null = null;

export async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await doFetch(path, init);
  const body = (await response.json()) as ApiResponse<T>;
  if (!response.ok || !body.success) {
    if (response.status === 401 && (await tryRefreshToken())) {
      const retryResponse = await doFetch(path, init);
      const retryBody = (await retryResponse.json()) as ApiResponse<T>;
      if (!retryResponse.ok || !retryBody.success) {
        throw new Error(retryBody.message || `请求失败，状态码：${retryResponse.status}`);
      }
      return retryBody.data;
    }
    throw new Error(body.message || `请求失败，状态码：${response.status}`);
  }
  return body.data;
}

async function doFetch(path: string, init?: RequestInit): Promise<Response> {
  const session = readSession();
  const authToken = session?.token ?? null;
  const isFormData = init?.body instanceof FormData;
  const defaultHeaders: Record<string, string> = {
    ...(authToken ? { Authorization: `Bearer ${authToken}` } : {}),
    ...(session?.userId ? { 'X-Operator-Id': String(session.userId) } : {}),
    ...(session?.name ? { 'X-Operator-Name': encodeHeaderValue(session.name) } : {}),
    ...(session?.role ? { 'X-Operator-Role': session.role } : {}),
  };
  if (!isFormData) {
    defaultHeaders['Content-Type'] = 'application/json';
  }

  return fetch(`${API_BASE}${path}`, {
    headers: {
      ...defaultHeaders,
      ...(init?.headers ?? {}),
    },
    ...init,
  });
}

async function tryRefreshToken(): Promise<boolean> {
  if (refreshingPromise) {
    return refreshingPromise;
  }
  const session = readSession();
  if (!session?.refreshToken) {
    return false;
  }

  refreshingPromise = (async () => {
    try {
      const response = await fetch(`${API_BASE}/admin/auth/refresh`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken: session.refreshToken }),
      });
      const body = (await response.json()) as ApiResponse<{
        token: string;
        refreshToken: string;
        expiresIn: number;
        userId: number;
        name: string;
        role: string;
      }>;
      if (!response.ok || !body.success || !body.data?.token) {
        clearSession();
        return false;
      }

      const next = {
        ...session,
        token: body.data.token,
        refreshToken: body.data.refreshToken || session.refreshToken,
        expiresAt: body.data.expiresIn ? Date.now() + Number(body.data.expiresIn) * 1000 : session.expiresAt,
        userId: body.data.userId || session.userId,
        name: body.data.name || session.name,
        role: body.data.role || session.role,
      };
      localStorage.setItem(SESSION_KEY, JSON.stringify(next));
      return true;
    } catch {
      clearSession();
      return false;
    } finally {
      refreshingPromise = null;
    }
  })();

  return refreshingPromise;
}

function readSession(): {
  token?: string;
  refreshToken?: string;
  expiresAt?: number;
  userId?: number;
  name?: string;
  role?: string;
} | null {
  const raw = localStorage.getItem(SESSION_KEY);
  if (!raw) {
    return null;
  }
  try {
    return JSON.parse(raw) as {
      token?: string;
      refreshToken?: string;
      expiresAt?: number;
      userId?: number;
      name?: string;
      role?: string;
    };
  } catch {
    return null;
  }
}

function encodeHeaderValue(value: string): string {
  try {
    // fetch only accepts ISO-8859-1 header values in browsers; encode unicode safely.
    return encodeURIComponent(value);
  } catch {
    return value;
  }
}

function clearSession(): void {
  localStorage.removeItem(SESSION_KEY);
}
