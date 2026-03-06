import { request } from './http';
import type { PerfApiMetric, PerfOverview, PerfSqlMetric, PerfTrendPoint } from './types';

function toQuery(params: Record<string, string | number | undefined | null>) {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value === undefined || value === null || value === '') return;
    search.set(key, String(value));
  });
  const query = search.toString();
  return query ? `?${query}` : '';
}

export function getPerfOverview(hours = 24) {
  return request<PerfOverview>(`/admin/perf/overview${toQuery({ hours })}`);
}

export function getPerfTrends(minutes = 120) {
  return request<PerfTrendPoint[]>(`/admin/perf/trends${toQuery({ minutes })}`);
}

export function getPerfSlowApis(hours = 24, limit = 50) {
  return request<PerfApiMetric[]>(`/admin/perf/slow-apis${toQuery({ hours, limit })}`);
}

export function getPerfSlowSql(hours = 24, limit = 50) {
  return request<PerfSqlMetric[]>(`/admin/perf/slow-sql${toQuery({ hours, limit })}`);
}
