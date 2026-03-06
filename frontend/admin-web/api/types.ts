export type WorkOrderStatus = 'PENDING' | 'ASSIGNED' | 'IN_PROGRESS' | 'COMPLETED' | 'CLOSED';
export type NoticeLevel = 'NORMAL' | 'URGENT';
export type NoticeStatus = 'DRAFT' | 'PUBLISHED' | 'EXPIRED' | 'REVOKED';
export type NoticeReceiptType = 'READ' | 'ACK';
export type ImSessionStatus = 'ACTIVE' | 'READ_ONLY';

export interface ApiResponse<T> {
  success: boolean;
  data: T;
  message: string;
}

export type AdminRole = 'ADMIN' | 'MANAGER' | 'STAFF';
export type StaffStatus = 'ENABLED' | 'DISABLED';

export interface AdminLoginPayload {
  userId: number;
  role: AdminRole;
  name: string;
  mobile: string;
  token: string;
  wechatBound: boolean;
  bindRequired: boolean;
}

export interface AdminPasswordLoginRequest {
  mobile: string;
  password: string;
}

export interface AdminWechatLoginRequest {
  wechatOpenId: string;
  mobile?: string;
  password?: string;
}

export interface AdminStaffItem {
  id: number;
  uid: string;
  role: AdminRole;
  name: string;
  mobile: string;
  status: StaffStatus;
  wechatBound: boolean;
  lastLoginAt?: string;
  createdAt: string;
}

export interface AdminStaffCreateRequest {
  name: string;
  mobile: string;
  role: AdminRole;
  password: string;
  wechatOpenId?: string;
}

export interface AdminStaffStatusUpdateRequest {
  status: StaffStatus;
}

export interface NoticeTargetItem {
  targetType: 'ALL' | 'BUILDING' | 'UNIT';
  targetValue: string;
}

export interface NoticeCreateRequest {
  title: string;
  contentRich: string;
  level: NoticeLevel;
  noticeType: 'GENERAL' | 'SAFETY';
  pinned: boolean;
  effectiveStartAt: string;
  effectiveEndAt: string;
  publisherId: number;
  status?: 'DRAFT' | 'PUBLISHED';
  targets: NoticeTargetItem[];
}

export interface NoticeHistoryItem {
  id: number;
  title: string;
  contentRich: string;
  level: NoticeLevel;
  noticeType: 'GENERAL' | 'SAFETY';
  status: NoticeStatus;
  pinned: boolean;
  effectiveStartAt: string;
  effectiveEndAt: string;
  publisherId: number;
  createdAt: string;
  updatedAt: string;
}

export interface NoticeOperationLogItem {
  id: number;
  noticeId: number;
  operatorId: number;
  actionType: string;
  detailText?: string;
  createdAt: string;
}

export interface NoticeAdminDetail {
  notice: NoticeHistoryItem;
  targets: NoticeTargetItem[];
  operationLogs: NoticeOperationLogItem[];
}
