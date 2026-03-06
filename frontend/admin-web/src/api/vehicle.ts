import { request } from './http';
import type {
  PagedResponse,
  ParkingDiscountCampaignItem,
  ParkingFeeRuleItem,
  ParkingFinanceSummary,
  ParkingFeeOrderItem,
  ParkingRecordItem,
  ParkingReservationItem,
  ParkingSpaceItem,
  VehicleAlertItem,
  VehicleItem,
} from './types';

export function ownerRegisterVehicle(payload: {
  ownerId: number;
  plateNo: string;
  brand?: string;
  model?: string;
  color?: string;
  houseNo?: string;
  photoUrl?: string;
}): Promise<VehicleItem> {
  return request('/owner/vehicles/register', { method: 'POST', body: JSON.stringify(payload) });
}

export function ownerListVehicles(ownerId: number): Promise<VehicleItem[]> {
  return request(`/owner/vehicles?ownerId=${ownerId}`);
}

export function ownerUpdateVehicle(id: number, payload: {
  ownerId: number;
  brand?: string;
  model?: string;
  color?: string;
  houseNo?: string;
  photoUrl?: string;
}): Promise<VehicleItem> {
  return request(`/owner/vehicles/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
}

export function ownerDeleteVehicle(id: number, ownerId: number): Promise<void> {
  return request(`/owner/vehicles/${id}?ownerId=${ownerId}`, { method: 'DELETE' });
}

export function ownerUnbindVehicle(id: number, ownerId: number): Promise<VehicleItem> {
  return request(`/owner/vehicles/${id}/unbind?ownerId=${ownerId}`, { method: 'POST' });
}

export function ownerRegisterVisitor(payload: {
  ownerId: number;
  plateNo: string;
  spaceId?: number;
  reserveStartAt: string;
  reserveEndAt: string;
  noteText?: string;
}): Promise<ParkingReservationItem> {
  return request('/owner/vehicles/visitor-register', { method: 'POST', body: JSON.stringify(payload) });
}

export function ownerReserveSpace(payload: {
  ownerId: number;
  vehicleId?: number;
  plateNo?: string;
  spaceId?: number;
  reserveStartAt: string;
  reserveEndAt: string;
  noteText?: string;
}): Promise<ParkingReservationItem> {
  return request('/owner/vehicles/reservations', { method: 'POST', body: JSON.stringify(payload) });
}

export function ownerParkingRecords(ownerId: number): Promise<ParkingRecordItem[]> {
  return request(`/owner/vehicles/parking-records?ownerId=${ownerId}`);
}

export function ownerFeeOrders(ownerId: number): Promise<ParkingFeeOrderItem[]> {
  return request(`/owner/vehicles/fee-orders?ownerId=${ownerId}`);
}

export function ownerPayFeeOrder(id: number, ownerId: number): Promise<ParkingFeeOrderItem> {
  return request(`/owner/vehicles/fee-orders/${id}/pay?ownerId=${ownerId}`, { method: 'POST' });
}

export function adminListVehicles(params: {
  plateNo?: string;
  houseNo?: string;
  ownerName?: string;
  ownerMobile?: string;
  status?: string;
  page?: number;
  size?: number;
}): Promise<PagedResponse<VehicleItem>> {
  const query = new URLSearchParams();
  if (params.plateNo) query.set('plateNo', params.plateNo);
  if (params.houseNo) query.set('houseNo', params.houseNo);
  if (params.ownerName) query.set('ownerName', params.ownerName);
  if (params.ownerMobile) query.set('ownerMobile', params.ownerMobile);
  if (params.status) query.set('status', params.status);
  if (params.page !== undefined) query.set('page', String(params.page));
  if (params.size !== undefined) query.set('size', String(params.size));
  return request(`/admin/vehicles?${query.toString()}`);
}

export function adminGetVehicleById(id: number): Promise<{ vehicle: VehicleItem }> {
  return request(`/admin/vehicles/${id}`);
}

export function adminAuditVehicle(id: number, payload: { status: string; remark?: string }): Promise<VehicleItem> {
  return request(`/admin/vehicles/${id}/audit`, { method: 'PATCH', body: JSON.stringify(payload) });
}

export function adminCreateVehicle(payload: {
  ownerId: number;
  plateNo: string;
  brand?: string;
  model?: string;
  color?: string;
  houseNo?: string;
  photoUrl?: string;
}): Promise<VehicleItem> {
  return request('/admin/vehicles', { method: 'POST', body: JSON.stringify(payload) });
}

export function adminUpdateVehicle(id: number, payload: {
  brand?: string;
  model?: string;
  color?: string;
  houseNo?: string;
  photoUrl?: string;
}): Promise<VehicleItem> {
  return request(`/admin/vehicles/${id}`, { method: 'PUT', body: JSON.stringify(payload) });
}

export function adminDeleteVehicle(id: number): Promise<void> {
  return request(`/admin/vehicles/${id}`, { method: 'DELETE' });
}

export function adminVehicleStats(): Promise<{
  totalVehicles: number;
  pendingVehicles: number;
  approvedVehicles: number;
  openAlerts: number;
}> {
  return request('/admin/vehicles/stats');
}

export function adminExportVehicles(status?: string): Promise<VehicleItem[]> {
  return request(`/admin/vehicles/export${status ? `?status=${status}` : ''}`);
}

export function adminListParkingSpaces(params: {
  status?: string;
  type?: string;
  keyword?: string;
  page?: number;
  size?: number;
}): Promise<PagedResponse<ParkingSpaceItem>> {
  const query = new URLSearchParams();
  if (params.status) query.set('status', params.status);
  if (params.type) query.set('type', params.type);
  if (params.keyword) query.set('keyword', params.keyword);
  if (params.page !== undefined) query.set('page', String(params.page));
  if (params.size !== undefined) query.set('size', String(params.size));
  return request(`/admin/vehicles/parking-spaces?${query.toString()}`);
}

export function adminSaveParkingSpace(payload: {
  id?: number;
  spaceCode: string;
  areaName?: string;
  areaBuilding?: string;
  areaFloor?: string;
  areaZone?: string;
  spaceType?: string;
  status?: string;
  remark?: string;
}): Promise<ParkingSpaceItem> {
  return request('/admin/vehicles/parking-spaces', { method: 'POST', body: JSON.stringify(payload) });
}

export function adminDeleteParkingSpace(id: number): Promise<void> {
  return request(`/admin/vehicles/parking-spaces/${id}`, { method: 'DELETE' });
}

export function adminAssignParkingSpace(id: number, payload: {
  ownerId: number;
  vehicleId?: number;
  expireAt?: string;
}): Promise<ParkingSpaceItem> {
  return request(`/admin/vehicles/parking-spaces/${id}/assign`, { method: 'POST', body: JSON.stringify(payload) });
}

export function adminUnbindParkingSpace(id: number): Promise<ParkingSpaceItem> {
  return request(`/admin/vehicles/parking-spaces/${id}/unbind`, { method: 'POST' });
}

export function adminParkingStats(): Promise<{
  totalSpaces: number;
  vacantSpaces: number;
  occupiedSpaces: number;
  reservedSpaces: number;
}> {
  return request('/admin/vehicles/parking-stats');
}

export function adminListParkingReservations(params: {
  plateNo?: string;
  status?: string;
  page?: number;
  size?: number;
}): Promise<PagedResponse<ParkingReservationItem>> {
  const query = new URLSearchParams();
  if (params.plateNo) query.set('plateNo', params.plateNo);
  if (params.status) query.set('status', params.status);
  if (params.page !== undefined) query.set('page', String(params.page));
  if (params.size !== undefined) query.set('size', String(params.size));
  return request(`/admin/vehicles/reservations?${query.toString()}`);
}

export function adminReviewParkingReservation(id: number, payload: {
  status: 'APPROVED' | 'REJECTED';
  remark?: string;
}): Promise<ParkingReservationItem> {
  return request(`/admin/vehicles/reservations/${id}`, { method: 'PATCH', body: JSON.stringify(payload) });
}

export function adminListVehicleAlerts(params: {
  type?: string;
  status?: string;
  page?: number;
  size?: number;
}): Promise<PagedResponse<VehicleAlertItem>> {
  const query = new URLSearchParams();
  if (params.type) query.set('type', params.type);
  if (params.status) query.set('status', params.status);
  if (params.page !== undefined) query.set('page', String(params.page));
  if (params.size !== undefined) query.set('size', String(params.size));
  return request(`/admin/vehicles/alerts?${query.toString()}`);
}

export function adminHandleVehicleAlert(id: number, payload: {
  handlerId: number;
  status?: string;
  detailText?: string;
}): Promise<VehicleAlertItem> {
  return request(`/admin/vehicles/alerts/${id}`, { method: 'PATCH', body: JSON.stringify(payload) });
}

export function adminDetectVehicleAlerts(): Promise<{ detectedCount: number }> {
  return request('/admin/vehicles/alerts/detect', { method: 'POST' });
}

export function adminCreateFeeOrder(payload: {
  ownerId: number;
  vehicleId?: number;
  orderType?: string;
  amount: number;
  dueAt?: string;
  remark?: string;
}): Promise<ParkingFeeOrderItem> {
  return request('/admin/vehicles/fee-orders', { method: 'POST', body: JSON.stringify(payload) });
}

export function adminImportVehicles(file: File, autoApprove = false): Promise<{
  imported: number;
  updated: number;
  errorCount: number;
  errors: string[];
}> {
  const formData = new FormData();
  formData.append('file', file);
  return request(`/admin/vehicles/import?autoApprove=${autoApprove}`, { method: 'POST', body: formData });
}

export function adminListParkingFeeRules(): Promise<ParkingFeeRuleItem[]> {
  return request('/admin/vehicles/fee-rules');
}

export function adminSaveParkingFeeRule(payload: {
  id?: number;
  ruleName: string;
  ruleType?: string;
  priceAmount: number;
  unitText?: string;
  enabled?: boolean;
  remark?: string;
}): Promise<ParkingFeeRuleItem> {
  return request('/admin/vehicles/fee-rules', { method: 'POST', body: JSON.stringify(payload) });
}

export function adminListParkingDiscountCampaigns(): Promise<ParkingDiscountCampaignItem[]> {
  return request('/admin/vehicles/discount-campaigns');
}

export function adminSaveParkingDiscountCampaign(payload: {
  id?: number;
  campaignName: string;
  discountType?: string;
  discountValue: number;
  minAmount?: number;
  startAt: string;
  endAt: string;
  enabled?: boolean;
  remark?: string;
}): Promise<ParkingDiscountCampaignItem> {
  return request('/admin/vehicles/discount-campaigns', { method: 'POST', body: JSON.stringify(payload) });
}

export function adminParkingFinanceSummary(params?: { from?: string; to?: string }): Promise<ParkingFinanceSummary> {
  const query = new URLSearchParams();
  if (params?.from) query.set('from', params.from);
  if (params?.to) query.set('to', params.to);
  const suffix = query.toString();
  return request(`/admin/vehicles/finance-summary${suffix ? `?${suffix}` : ''}`);
}
