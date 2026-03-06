export type WorkOrderStatus = 'PENDING' | 'ASSIGNED' | 'IN_PROGRESS' | 'COMPLETED' | 'CLOSED';
export type NoticeLevel = 'NORMAL' | 'URGENT';
export type NoticeReceiptType = 'READ' | 'ACK';
export type ImSessionStatus = 'ACTIVE' | 'READ_ONLY';

export interface ApiResponse<T> {
  success: boolean;
  data: T;
  message: string;
}
