import { request } from './http';
import type {
  WorkOrder,
  WorkOrderCreateRequest,
  WorkOrderTimelineItem,
  WorkOrderAssignment,
  WorkOrderEvaluation,
  WorkOrderAppeal,
  WorkOrderClaimRequest,
  WorkOrderAssignRequest,
  WorkOrderProcessLogRequest,
  WorkOrderCompleteRequest,
  WorkOrderEvaluateRequest,
  WorkOrderAppealRequest,
  WorkOrderListParams,
  WorkOrderDashboardSummary,
  WorkOrderKanbanColumn,
  WorkOrderEvalTagItem,
  StaffRatingRankItem,
  StaffRatingTrendItem,
  WorkOrderRatingSummary,
  PagedResponse,
  SupervisionTask,
  SupervisionResultRequest,
} from './types';

export function createWorkOrder(payload: WorkOrderCreateRequest): Promise<WorkOrder> {
  return request('/work-orders', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function getWorkOrder(id: number): Promise<WorkOrder> {
  return request(`/work-orders/${id}`);
}

export function getWorkOrderTimeline(id: number): Promise<WorkOrderTimelineItem[]> {
  return request(`/work-orders/${id}/timeline`);
}

export function claimWorkOrder(
  id: number,
  payload: WorkOrderClaimRequest,
): Promise<WorkOrderAssignment> {
  return request(`/work-orders/${id}/claim`, {
    method: 'POST',
    body: JSON.stringify({ staffId: payload.operatorId }),
  });
}

export function assignWorkOrder(
  id: number,
  payload: WorkOrderAssignRequest,
): Promise<WorkOrderAssignment> {
  return request(`/work-orders/${id}/assign`, {
    method: 'POST',
    body: JSON.stringify({
      adminId: payload.operatorId,
      staffId: payload.assigneeId,
      remark: payload.remark,
    }),
  });
}

export function addProcessLog(
  id: number,
  payload: WorkOrderProcessLogRequest,
): Promise<WorkOrderTimelineItem> {
  return request(`/work-orders/${id}/process-logs`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function completeWorkOrder(
  id: number,
  payload: WorkOrderCompleteRequest,
): Promise<WorkOrder> {
  return request(`/work-orders/${id}/complete`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function evaluateWorkOrder(
  id: number,
  payload: WorkOrderEvaluateRequest,
): Promise<WorkOrderEvaluation> {
  return request(`/work-orders/${id}/evaluate`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function updateEvaluateWorkOrder(
  id: number,
  payload: WorkOrderEvaluateRequest,
): Promise<WorkOrderEvaluation> {
  return request(`/work-orders/${id}/evaluate`, {
    method: 'PUT',
    body: JSON.stringify(payload),
  });
}

export function getWorkOrderEvaluation(
  id: number,
  ownerId?: number,
): Promise<WorkOrderEvaluation> {
  const query = new URLSearchParams();
  if (ownerId) query.set('ownerId', String(ownerId));
  const suffix = query.toString();
  return request(`/work-orders/${id}/evaluation${suffix ? `?${suffix}` : ''}`);
}

export function appealWorkOrder(
  id: number,
  payload: WorkOrderAppealRequest,
): Promise<WorkOrderAppeal> {
  return request(`/work-orders/${id}/appeals`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function listWorkOrders(params: WorkOrderListParams): Promise<PagedResponse<WorkOrder>> {
  const query = new URLSearchParams();
  if (params.ownerId) query.set('ownerId', String(params.ownerId));
  if (params.status) query.set('status', params.status);
  if (params.category) query.set('category', params.category);
  if (params.assigneeId) query.set('assigneeId', String(params.assigneeId));
  if (params.houseId) query.set('houseId', String(params.houseId));
  if (params.page !== undefined) query.set('page', String(params.page));
  if (params.size !== undefined) query.set('size', String(params.size));
  if (params.sort) query.set('sort', params.sort);
  const suffix = query.toString();
  return request(`/work-orders${suffix ? `?${suffix}` : ''}`);
}

export function getWorkOrderDashboardSummary(): Promise<WorkOrderDashboardSummary> {
  return request('/work-orders/dashboard/summary');
}

export function getWorkOrderKanban(params?: {
  overdueOnly?: boolean;
  category?: string;
  from?: string;
  to?: string;
  houseId?: number;
  minStar?: number;
  maxStar?: number;
}): Promise<{ pending: WorkOrder[]; inProgress: WorkOrder[]; resolved: WorkOrder[] }> {
  const query = new URLSearchParams();
  if (params?.overdueOnly) query.set('overdueOnly', 'true');
  if (params?.category) query.set('category', params.category);
  if (params?.from) query.set('from', params.from);
  if (params?.to) query.set('to', params.to);
  if (params?.houseId) query.set('houseId', String(params.houseId));
  if (params?.minStar !== undefined) query.set('minStar', String(params.minStar));
  if (params?.maxStar !== undefined) query.set('maxStar', String(params.maxStar));
  const suffix = query.toString();
  return request(`/work-orders/dashboard/kanban${suffix ? `?${suffix}` : ''}`);
}

export function batchAssignWorkOrder(payload: {
  workOrderIds: number[];
  operatorId: number;
  assigneeId: number;
  remark?: string;
}): Promise<WorkOrder[]> {
  return request('/work-orders/batch-assign', {
    method: 'POST',
    body: JSON.stringify({
      workOrderIds: payload.workOrderIds,
      assign: {
        adminId: payload.operatorId,
        staffId: payload.assigneeId,
        remark: payload.remark,
      },
    }),
  });
}

export function getWorkOrderAttachments(workOrderId: number, requesterId: number) {
  return request<Array<{ attachmentId: number; fileName: string; contentType: string; fileSize: number; url: string }>>(
    `/work-orders/${workOrderId}/attachments?requesterId=${requesterId}`,
  );
}

export function uploadWorkOrderAttachment(file: File, uploaderId?: number) {
  const formData = new FormData();
  formData.append('file', file);
  if (uploaderId !== undefined) {
    formData.append('uploaderId', String(uploaderId));
  }
  return request<{ attachmentId: number; fileName: string; contentType: string; fileSize: number; url: string }>(
    '/work-orders/attachments/upload',
    {
      method: 'POST',
      body: formData,
    },
  );
}

export function getWorkOrderEvalTags(enabledOnly = true): Promise<WorkOrderEvalTagItem[]> {
  const query = new URLSearchParams();
  if (enabledOnly) query.set('enabledOnly', 'true');
  const suffix = query.toString();
  return request(`/admin/work-order-eval-tags${suffix ? `?${suffix}` : ''}`);
}

type WorkOrderEvalTagPayload = {
  tagCode: string;
  tagName: string;
  sentiment: 'POSITIVE' | 'NEGATIVE';
  sortNo: number;
  enabled?: boolean;
};

export function createWorkOrderEvalTag(payload: WorkOrderEvalTagPayload): Promise<WorkOrderEvalTagItem> {
  return request('/admin/work-order-eval-tags', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function updateWorkOrderEvalTag(id: number, payload: WorkOrderEvalTagPayload): Promise<WorkOrderEvalTagItem> {
  return request(`/admin/work-order-eval-tags/${id}`, {
    method: 'PATCH',
    body: JSON.stringify(payload),
  });
}

export function updateWorkOrderEvalTagStatus(id: number, enabled: boolean): Promise<WorkOrderEvalTagItem> {
  return request(`/admin/work-order-eval-tags/${id}/status`, {
    method: 'PATCH',
    body: JSON.stringify({ enabled }),
  });
}

export function getStaffRatingRanking(params: {
  from?: string;
  to?: string;
  department?: string;
  staffId?: number;
  page?: number;
  size?: number;
}): Promise<PagedResponse<StaffRatingRankItem>> {
  const query = new URLSearchParams();
  if (params.from) query.set('from', params.from);
  if (params.to) query.set('to', params.to);
  if (params.department) query.set('department', params.department);
  if (params.staffId) query.set('staffId', String(params.staffId));
  if (params.page !== undefined) query.set('page', String(params.page));
  if (params.size !== undefined) query.set('size', String(params.size));
  return request(`/work-orders/ratings/ranking?${query.toString()}`);
}

export function getStaffRatingTrend(staffId: number, days = 30): Promise<StaffRatingTrendItem[]> {
  return request(`/work-orders/ratings/staff/${staffId}/trend?days=${days}`);
}

export function getWorkOrderRatingSummary(params?: { from?: string; to?: string }): Promise<WorkOrderRatingSummary> {
  const query = new URLSearchParams();
  if (params?.from) query.set('from', params.from);
  if (params?.to) query.set('to', params.to);
  const suffix = query.toString();
  return request(`/work-orders/ratings/summary${suffix ? `?${suffix}` : ''}`);
}

export function getSupervisionTask(workOrderId: number): Promise<SupervisionTask | null> {
  return request(`/work-orders/${workOrderId}/supervision`);
}

export function submitSupervisionResult(
  workOrderId: number,
  payload: SupervisionResultRequest,
): Promise<SupervisionTask> {
  return request(`/work-orders/${workOrderId}/supervision-result`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}
