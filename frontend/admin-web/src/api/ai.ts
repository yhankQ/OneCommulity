import { request } from './http';
import type {
  AiChatRequest,
  AiChatResponse,
  AiProviderCode,
  AiProviderConfig,
  AiProviderConfigSaveRequest,
  AiSummaryRecord,
  AiSummaryRecordSaveRequest,
  OwnerAiImageSummaryRequest,
  OwnerAiImageSummaryResponse,
  PagedResponse,
} from './types';

export function listAiProviders(): Promise<AiProviderConfig[]> {
  return request<AiProviderConfig[]>('/admin/ai/providers');
}

export function getActiveAiProvider(): Promise<AiProviderConfig> {
  return request<AiProviderConfig>('/admin/ai/providers/active');
}

export function saveAiProviderConfig(payload: AiProviderConfigSaveRequest): Promise<AiProviderConfig> {
  return request<AiProviderConfig>('/admin/ai/providers', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function activateAiProvider(providerCode: AiProviderCode): Promise<AiProviderConfig> {
  return request<AiProviderConfig>(`/admin/ai/providers/${providerCode}/activate`, {
    method: 'POST',
  });
}

export function deleteAiProvider(providerCode: AiProviderCode): Promise<void> {
  return request<void>(`/admin/ai/providers/${providerCode}`, {
    method: 'DELETE',
  });
}

export function aiChat(payload: AiChatRequest): Promise<AiChatResponse> {
  return request<AiChatResponse>('/admin/ai/chat', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function saveAiSummaryRecord(payload: AiSummaryRecordSaveRequest): Promise<AiSummaryRecord> {
  return request<AiSummaryRecord>('/admin/ai/summaries', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function listAiSummaryRecords(params?: { moduleCode?: string; page?: number; size?: number }): Promise<PagedResponse<AiSummaryRecord>> {
  const query = new URLSearchParams();
  if (params?.moduleCode) query.set('moduleCode', params.moduleCode);
  if (params?.page !== undefined) query.set('page', String(params.page));
  if (params?.size !== undefined) query.set('size', String(params.size));
  const suffix = query.toString();
  return request<PagedResponse<AiSummaryRecord>>(`/admin/ai/summaries${suffix ? `?${suffix}` : ''}`);
}

export function summarizeOwnerImages(payload: OwnerAiImageSummaryRequest): Promise<OwnerAiImageSummaryResponse> {
  return request<OwnerAiImageSummaryResponse>('/owner/ai/image-summary', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}
