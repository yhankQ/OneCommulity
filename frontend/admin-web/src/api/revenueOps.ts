import { request } from './http';
import type {
  PagedResponse,
  RevenueContractItem,
  RevenueProjectItem,
  RevenueReceivableItem,
  RevenueReceiptItem,
  RevenueResourcePointItem,
  RevenueStatsByBusiness,
  RevenueStatsOverview,
  RevenueStatsProjectRank,
  RevenueStatsTrend,
} from './types';

function withQuery(path: string, params: Record<string, unknown>): string {
  const query = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value === undefined || value === null || value === '') return;
    query.set(key, String(value));
  });
  const suffix = query.toString();
  return suffix ? `${path}?${suffix}` : path;
}

export function adminListRevenueProjects(params: {
  keyword?: string;
  businessType?: string;
  status?: string;
  area?: string;
  page?: number;
  size?: number;
}): Promise<PagedResponse<RevenueProjectItem>> {
  return request(withQuery('/admin/revenue-ops/projects', params));
}

export function adminSaveRevenueProject(payload: {
  id?: number;
  projectName: string;
  businessType: string;
  buildingName?: string;
  areaName?: string;
  ownerUserId?: number;
  status?: string;
  remark?: string;
}): Promise<RevenueProjectItem> {
  return request('/admin/revenue-ops/projects', { method: 'POST', body: JSON.stringify(payload) });
}

export function adminDeleteRevenueProject(id: number): Promise<void> {
  return request(`/admin/revenue-ops/projects/${id}`, { method: 'DELETE' });
}

export function adminListRevenueResourcePoints(params: {
  projectId?: number;
  keyword?: string;
  status?: string;
  rentableStatus?: string;
  page?: number;
  size?: number;
}): Promise<PagedResponse<RevenueResourcePointItem>> {
  return request(withQuery('/admin/revenue-ops/resource-points', params));
}

export function adminSaveRevenueResourcePoint(payload: {
  id?: number;
  projectId: number;
  pointCode: string;
  pointName?: string;
  locationText?: string;
  specText?: string;
  unitPrice?: number;
  pricingStrategy?: string;
  rentableStatus?: string;
  status?: string;
}): Promise<RevenueResourcePointItem> {
  return request('/admin/revenue-ops/resource-points', { method: 'POST', body: JSON.stringify(payload) });
}

export function adminDeleteRevenueResourcePoint(id: number): Promise<void> {
  return request(`/admin/revenue-ops/resource-points/${id}`, { method: 'DELETE' });
}

export function adminListRevenueContracts(params: {
  projectId?: number;
  resourcePointId?: number;
  businessType?: string;
  status?: string;
  keyword?: string;
  page?: number;
  size?: number;
}): Promise<PagedResponse<RevenueContractItem>> {
  return request(withQuery('/admin/revenue-ops/contracts', params));
}

export function adminSaveRevenueContract(payload: {
  id?: number;
  contractNo: string;
  partyName: string;
  businessType?: string;
  projectId: number;
  resourcePointId?: number;
  startDate: string;
  endDate: string;
  billingCycle?: string;
  amountRule?: string;
  amountValue: number;
  remark?: string;
}): Promise<RevenueContractItem> {
  return request('/admin/revenue-ops/contracts', { method: 'POST', body: JSON.stringify(payload) });
}

export function adminActivateRevenueContract(id: number): Promise<RevenueContractItem> {
  return request(`/admin/revenue-ops/contracts/${id}/activate`, { method: 'POST' });
}

export function adminTerminateRevenueContract(id: number): Promise<RevenueContractItem> {
  return request(`/admin/revenue-ops/contracts/${id}/terminate`, { method: 'POST' });
}

export function adminListRevenueReceivables(params: {
  contractId?: number;
  projectId?: number;
  businessType?: string;
  year?: number;
  month?: number;
  status?: string;
  page?: number;
  size?: number;
}): Promise<PagedResponse<RevenueReceivableItem>> {
  return request(withQuery('/admin/revenue-ops/receivables', params));
}

export function adminListRevenueReceipts(params: {
  contractId?: number;
  projectId?: number;
  businessType?: string;
  year?: number;
  month?: number;
  page?: number;
  size?: number;
}): Promise<PagedResponse<RevenueReceiptItem>> {
  return request(withQuery('/admin/revenue-ops/receipts', params));
}

export function adminSaveRevenueReceipt(payload: {
  contractId: number;
  receivableId?: number;
  periodYear?: number;
  periodMonth?: number;
  receiptDate?: string;
  amount: number;
  payMethod?: string;
  voucherNo?: string;
  remark?: string;
}): Promise<RevenueReceiptItem> {
  return request('/admin/revenue-ops/receipts', { method: 'POST', body: JSON.stringify(payload) });
}

export function adminRevenueStatsOverview(params: {
  year: number;
  month?: number;
  businessType?: string;
  projectId?: number;
  area?: string;
  caliber?: string;
}): Promise<RevenueStatsOverview> {
  return request(withQuery('/admin/revenue-ops/stats/overview', params));
}

export function adminRevenueStatsTrend(params: {
  granularity?: 'MONTH' | 'YEAR';
  year: number;
  month?: number;
  businessType?: string;
  projectId?: number;
  area?: string;
  caliber?: string;
}): Promise<RevenueStatsTrend> {
  return request(withQuery('/admin/revenue-ops/stats/trend', params));
}

export function adminRevenueStatsByBusiness(params: {
  year: number;
  month?: number;
  projectId?: number;
  area?: string;
  caliber?: string;
}): Promise<RevenueStatsByBusiness> {
  return request(withQuery('/admin/revenue-ops/stats/by-business', params));
}

export function adminRevenueStatsProjectRanking(params: {
  year: number;
  month?: number;
  businessType?: string;
  area?: string;
  topN?: number;
  caliber?: string;
}): Promise<RevenueStatsProjectRank> {
  return request(withQuery('/admin/revenue-ops/stats/project-ranking', params));
}
