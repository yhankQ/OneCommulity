import { useCallback, useMemo } from 'react';

interface DraftPayload<T> {
  savedAt: number;
  expireAt: number;
  data: T;
}

interface UsePageDraftOptions {
  userId?: number;
  pageKey: string;
  formKey: string;
  ttlMs?: number;
}

export function usePageDraft<T>(options: UsePageDraftOptions) {
  const storageKey = useMemo(() => {
    const uid = options.userId || 0;
    return `oc:draft:${uid}:${options.pageKey}:${options.formKey}`;
  }, [options.formKey, options.pageKey, options.userId]);

  const ttlMs = options.ttlMs ?? 7 * 24 * 60 * 60 * 1000;

  const saveDraft = useCallback(
    (data: T) => {
      const now = Date.now();
      const payload: DraftPayload<T> = {
        savedAt: now,
        expireAt: now + ttlMs,
        data,
      };
      window.localStorage.setItem(storageKey, JSON.stringify(payload));
    },
    [storageKey, ttlMs],
  );

  const restoreDraft = useCallback((): T | null => {
    const raw = window.localStorage.getItem(storageKey);
    if (!raw) return null;
    try {
      const payload = JSON.parse(raw) as DraftPayload<T>;
      if (!payload || typeof payload !== 'object') {
        window.localStorage.removeItem(storageKey);
        return null;
      }
      if (!payload.expireAt || payload.expireAt <= Date.now()) {
        window.localStorage.removeItem(storageKey);
        return null;
      }
      return payload.data;
    } catch {
      window.localStorage.removeItem(storageKey);
      return null;
    }
  }, [storageKey]);

  const clearDraft = useCallback(() => {
    window.localStorage.removeItem(storageKey);
  }, [storageKey]);

  return { storageKey, saveDraft, restoreDraft, clearDraft };
}
