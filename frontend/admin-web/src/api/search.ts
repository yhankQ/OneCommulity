import { request } from './http';
import type { GlobalSearchResponse } from './types';

export function adminGlobalSearch(keyword: string, limit = 6): Promise<GlobalSearchResponse> {
  const params = new URLSearchParams();
  params.set('q', keyword);
  params.set('limit', String(limit));
  return request<GlobalSearchResponse>(`/admin/search/global?${params.toString()}`);
}
