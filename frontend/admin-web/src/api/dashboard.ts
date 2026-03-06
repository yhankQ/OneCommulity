import { request } from './http';
import type {
  DashboardDelivery,
  DashboardEfficiency,
  DashboardFunnel,
  DashboardOverview,
  DashboardOwnerEngagement,
  DashboardQuality,
  DashboardQuery,
  DashboardRisk,
  DashboardStaffBenchmarkItem,
} from './types';

function buildQuery(params?: DashboardQuery) {
  const query = new URLSearchParams();
  if (!params) return '';
  if (params.from) query.set('from', params.from);
  if (params.to) query.set('to', params.to);
  if (params.communityId) query.set('communityId', String(params.communityId));
  if (params.buildingId) query.set('buildingId', String(params.buildingId));
  if (params.buildingName) query.set('buildingName', params.buildingName);
  if (params.teamId) query.set('teamId', String(params.teamId));
  if (params.staffId) query.set('staffId', String(params.staffId));
  if (params.staffName) query.set('staffName', params.staffName);
  if (params.category) query.set('category', params.category);
  if (params.urgency) query.set('urgency', params.urgency);
  if (params.granularity) query.set('granularity', params.granularity);
  const suffix = query.toString();
  return suffix ? `?${suffix}` : '';
}

export function getDashboardOverview(params?: DashboardQuery): Promise<DashboardOverview> {
  return request(`/admin/dashboard/overview${buildQuery(params)}`);
}

export function getDashboardEfficiency(params?: DashboardQuery): Promise<DashboardEfficiency> {
  return request(`/admin/dashboard/efficiency${buildQuery(params)}`);
}

export function getDashboardQuality(params?: DashboardQuery): Promise<DashboardQuality> {
  return request(`/admin/dashboard/quality${buildQuery(params)}`);
}

export function getDashboardOwnerEngagement(params?: DashboardQuery): Promise<DashboardOwnerEngagement> {
  return request(`/admin/dashboard/owner-engagement${buildQuery(params)}`);
}

export function getDashboardDelivery(params?: DashboardQuery): Promise<DashboardDelivery> {
  return request(`/admin/dashboard/delivery${buildQuery(params)}`);
}

export function getDashboardRisk(params?: DashboardQuery): Promise<DashboardRisk> {
  return request(`/admin/dashboard/risk${buildQuery(params)}`);
}

export function getDashboardStaffBenchmark(params?: DashboardQuery): Promise<DashboardStaffBenchmarkItem[]> {
  return request(`/admin/dashboard/staff-benchmark${buildQuery(params)}`);
}

export function getDashboardFunnel(params?: DashboardQuery): Promise<DashboardFunnel> {
  return request(`/admin/dashboard/funnel${buildQuery(params)}`);
}
