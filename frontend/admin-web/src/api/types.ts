export type NoticeLevel = 'NORMAL' | 'URGENT';
export type NoticeStatus = 'DRAFT' | 'PUBLISHED' | 'EXPIRED' | 'REVOKED';
export type NoticeReceiptType = 'READ' | 'ACK';
export type ImSessionStatus = 'ACTIVE' | 'READ_ONLY';

export interface ApiResponse<T> {
  success: boolean;
  data: T;
  message: string;
}

export type AdminRole = string;
export type StaffStatus = 'ENABLED' | 'DISABLED';
export type OwnerStatus = StaffStatus | 'CANCELLED';

export interface AdminLoginPayload {
  userId: number;
  role: AdminRole;
  name: string;
  mobile: string;
  token: string;
  refreshToken?: string;
  expiresIn?: number;
  wechatBound: boolean;
  bindRequired: boolean;
  wechatOpenId?: string;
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

export interface AdminWechatCodeLoginRequest {
  code: string;
  state: string;
}

export interface AdminWechatBindMobileRequest {
  wechatOpenId: string;
  mobile: string;
  password?: string;
}

export interface WechatAuthorizeUrlPayload {
  authUrl: string;
  state: string;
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
  department?: string;
  buildings?: string;
}

export interface AdminStaffCreateRequest {
  name: string;
  mobile: string;
  role: AdminRole;
  password: string;
  wechatOpenId?: string;
  department?: string;
  buildings?: string;
}

export interface AdminStaffUpdateRequest {
  name: string;
  mobile: string;
  role: AdminRole;
  department?: string;
  buildings?: string;
}

export interface AdminStaffStatusUpdateRequest {
  status: StaffStatus;
}

export interface AdminOwnerItem {
  id: number;
  uid: string;
  name: string;
  mobile: string;
  status: OwnerStatus;
  buildings?: string;
  wechatBound: boolean;
  blacklisted: boolean;
  favorite: boolean;
  adminRemark?: string;
  lastLoginAt?: string;
  createdAt: string;
}

export interface AdminOwnerCreateRequest {
  name: string;
  mobile: string;
  password: string;
  status?: OwnerStatus;
  buildings?: string;
  blacklisted?: boolean;
  favorite?: boolean;
  adminRemark?: string;
}

export interface AdminOwnerUpdateRequest {
  name: string;
  mobile: string;
  status?: OwnerStatus;
  buildings?: string;
  password?: string;
}

export interface AdminOwnerTagUpdateRequest {
  blacklisted?: boolean;
  favorite?: boolean;
  adminRemark?: string;
}

export interface DepartmentItem {
  id: number;
  deptCode: string;
  deptName: string;
  parentId?: number;
  sortNo: number;
  status: StaffStatus;
  remark?: string;
  createdAt: string;
  updatedAt: string;
}

export interface DepartmentCreateRequest {
  deptCode: string;
  deptName: string;
  parentId?: number;
  sortNo?: number;
  status?: StaffStatus;
  remark?: string;
}

export interface DepartmentUpdateRequest {
  deptName: string;
  parentId?: number;
  sortNo?: number;
  remark?: string;
}

export interface DepartmentStatusUpdateRequest {
  status: StaffStatus;
}

export interface RoleItem {
  id: number;
  roleCode: string;
  roleName: string;
  status: StaffStatus;
  dataScope?: string;
  remark?: string;
  system: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface RoleCreateRequest {
  roleCode: string;
  roleName: string;
  status?: StaffStatus;
  dataScope?: string;
  remark?: string;
}

export interface RoleUpdateRequest {
  roleName: string;
  dataScope?: string;
  remark?: string;
}

export interface RoleStatusUpdateRequest {
  status: StaffStatus;
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface StaffOperationLog {
  id: number;
  staffId: number;
  staffName?: string;
  operatorId: number;
  operatorName: string;
  operationType: string;
  operationDetail: string;
  ipAddress?: string;
  userAgent?: string;
  createdAt: string;
}

export interface LoginLogItem {
  userId: number;
  name: string;
  mobile: string;
  role: string;
  status: string;
  lastLoginAt?: string;
}

export interface AuditSummary {
  totalEvents: number;
  failedLoginCount: number;
  highRiskCount: number;
  todayHighRiskCount: number;
}

export interface AuditEventItem {
  id: number;
  traceId: string;
  module: string;
  eventType: string;
  action: string;
  actorId?: number;
  actorName?: string;
  actorRole?: string;
  targetType?: string;
  targetId?: number;
  targetName?: string;
  result: string;
  riskLevel: string;
  ipAddress?: string;
  userAgent?: string;
  requestPath?: string;
  requestMethod?: string;
  errorCode?: string;
  errorMessage?: string;
  beforeJson?: string;
  afterJson?: string;
  extraJson?: string;
  integrityHash?: string;
  createdAt: string;
}

export interface AuditLoginEventItem {
  id: number;
  traceId: string;
  userId?: number;
  mobile?: string;
  loginType: string;
  result: string;
  failureReason?: string;
  ipAddress?: string;
  userAgent?: string;
  deviceFingerprint?: string;
  geoCity?: string;
  createdAt: string;
}

export interface AuditRiskAlertItem {
  id: number;
  ruleCode: string;
  riskLevel: string;
  auditEventId?: number;
  status: 'OPEN' | 'IGNORED' | 'RESOLVED';
  handlerId?: number;
  resolvedAt?: string;
  note?: string;
  createdAt: string;
}

export interface AuditReplayNode {
  id: number;
  traceId?: string;
  module?: string;
  eventType?: string;
  action?: string;
  actorId?: number;
  actorName?: string;
  actorRole?: string;
  targetType?: string;
  targetId?: number;
  targetName?: string;
  result?: string;
  riskLevel?: string;
  requestPath?: string;
  requestMethod?: string;
  createdAt: string;
}

export interface AuditDiffEntry {
  path: string;
  changeType: 'ADD' | 'REMOVE' | 'MODIFY' | string;
  beforeValue?: string;
  afterValue?: string;
}

export interface GlobalSearchResult {
  type: 'WORK_ORDER' | 'VEHICLE' | 'CONTRACT' | 'OWNER' | 'STAFF' | string;
  id: number;
  title: string;
  subtitle?: string;
  pageKey: string;
  targetId: number;
}

export interface GlobalSearchGroup {
  type: string;
  count: number;
  items: GlobalSearchResult[];
}

export interface GlobalSearchResponse {
  keyword: string;
  groups: GlobalSearchGroup[];
  items: GlobalSearchResult[];
}

export interface DetailAction {
  key: 'edit' | 'flow' | 'export' | 'copy-id' | 'logs' | string;
  label: string;
}

export interface SystemConfigItem {
  id: number;
  configKey: string;
  configGroup: string;
  valueType: string;
  valueJson?: string;
  enabled: boolean;
  versionNo: number;
  remark?: string;
  updatedAt?: string;
}

export interface SystemConfigHistoryItem {
  id: number;
  configKey: string;
  configGroup: string;
  valueType: string;
  valueJson?: string;
  enabled: boolean;
  versionNo: number;
  remark?: string;
  createdAt: string;
}

export interface PerfOverview {
  from: string;
  to: string;
  totalApiCount: number;
  failApiCount: number;
  failRate: number;
  avgApiCostMs: number;
  slowApiCount: number;
  slowSqlCount: number;
  apiSlowThresholdMs: number;
  sqlSlowThresholdMs: number;
}

export interface PerfTrendPoint {
  bucket: string;
  totalCount: number;
  failCount: number;
  failRate: number;
  avgCostMs: number;
}

export interface PerfApiMetric {
  id: number;
  requestPath: string;
  requestMethod: string;
  statusCode: number;
  success: boolean;
  durationMs: number;
  operatorId?: number;
  traceId?: string;
  errorMessage?: string;
  createdAt: string;
}

export interface PerfSqlMetric {
  id: number;
  sqlTemplate: string;
  sqlType: string;
  elapsedMs: number;
  success: boolean;
  traceId?: string;
  requestPath?: string;
  errorMessage?: string;
  createdAt: string;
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

export interface NoticeAttachmentItem {
  id: number;
  mediaType: 'IMAGE' | 'VIDEO' | 'FILE';
  fileName: string;
  fileUrl: string;
  fileSize: number;
  sortNo: number;
  uploadedBy: number;
  createdAt: string;
}

export interface NoticeOperationLogItem {
  id: number;
  operatorId: number;
  operatorName?: string;
  actionType: string;
  detailText: string;
  createdAt: string;
}

export interface NoticeAdminDetail {
  notice: NoticeHistoryItem;
  targets: NoticeTargetItem[];
  attachments: NoticeAttachmentItem[];
  operationLogs: NoticeOperationLogItem[];
}

export type WorkOrderCategory = 'REPAIR' | 'COMPLAINT' | 'CONSULT' | 'OTHER';
export type WorkOrderStatus = 'PENDING' | 'ASSIGNED' | 'IN_PROGRESS' | 'COMPLETED' | 'CLOSED';

  export interface WorkOrder {
    id: number;
    code: string;
  ownerId: number;
  ownerName?: string;
  houseId?: number;
  houseInfo?: string;
  category: WorkOrderCategory;
  contentText: string;
  locationText?: string;
    status: WorkOrderStatus;
    acceptedBy?: number;
    acceptedByName?: string;
    acceptedByMobile?: string;
    processorId?: number;
    processorName?: string;
    processorMobile?: string;
    assignedBy?: number;
  completedAt?: string;
  closedAt?: string;
  completedBy?: number;
  evaluationSummary?: {
    star: number;
    tagNames: string[];
    commentText?: string;
    evaluatedAt: string;
    isEdited: boolean;
  } | null;
  createdAt: string;
  updatedAt: string;
}

export interface WorkOrderCreateRequest {
  ownerId: number;
  category: WorkOrderCategory;
  contentText: string;
  locationText: string;
  imageUrls: string[];
  attachmentIds?: number[];
  houseId?: number;
}

export interface OwnerAiImageSummaryRequest {
  imageDataUrls: string[];
  category?: string;
  locationText?: string;
  userHint?: string;
}

export interface OwnerAiImageSummaryResponse {
  providerCode: string;
  modelName: string;
  content: string;
  usedAt: string;
}

export interface WorkOrderTimelineItem {
  id: number;
  actionType: string;
  operatorId: number;
  operatorName?: string;
  contentText: string;
  mediaUrls?: string;
  createdAt: string;
}

export interface WorkOrderAssignment {
  id: number;
  workOrderId: number;
  actionType: string;
  fromUserId?: number;
  fromUserName?: string;
  toUserId: number;
  toUserName?: string;
  actionAt: string;
  remark?: string;
}

export interface WorkOrderEvaluation {
  id: number;
  workOrderId: number;
  ownerId: number;
  star: number;
  commentText?: string;
  tags?: WorkOrderEvalTagItem[];
  edited?: boolean;
  editedAt?: string;
  editCount?: number;
  canEdit?: boolean;
  editableSecondsLeft?: number;
  createdAt: string;
}

export interface WorkOrderEvalTagItem {
  id: number;
  tagCode: string;
  tagName: string;
  sentiment: 'POSITIVE' | 'NEGATIVE';
  enabled: boolean;
  sortNo: number;
}

export interface WorkOrderAppeal {
  id: number;
  workOrderId: number;
  ownerId: number;
  reason: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED';
  createdAt: string;
}

export interface WorkOrderClaimRequest {
  operatorId: number;
}

export interface WorkOrderAssignRequest {
  operatorId: number;
  assigneeId: number;
  remark?: string;
}

export interface WorkOrderProcessLogRequest {
  operatorId: number;
  actionType: string;
  contentText: string;
  mediaUrls?: string;
}

export interface WorkOrderCompleteRequest {
  operatorId: number;
}

export interface WorkOrderEvaluateRequest {
  ownerId: number;
  star: number;
  commentText?: string;
  tagIds?: number[];
}

export interface WorkOrderAppealRequest {
  ownerId: number;
  reason: string;
}

export interface WorkOrderListParams {
  ownerId?: number;
  status?: WorkOrderStatus;
  category?: WorkOrderCategory;
  assigneeId?: number;
  houseId?: number;
  page?: number;
  size?: number;
  sort?: string;
}

export interface WorkOrderDashboardSummary {
  pendingCount: number;
  inProgressCount: number;
  overdueCount: number;
  todayClosedCount: number;
}

export interface StaffRatingRankItem {
  rank: number;
  staffId: number;
  staffName: string;
  department?: string;
  evaluationCount: number;
  positiveCount: number;
  positiveRate: number;
  averageStar: number;
  weightedScore: number;
}

export interface StaffRatingTrendItem {
  date: string;
  evaluationCount: number;
  averageStar: number;
  positiveRate: number;
}

export interface WorkOrderRatingSummary {
  evaluationCount: number;
  positiveCount: number;
  positiveRate: number;
  averageStar: number;
}

export interface WorkOrderKanbanColumn {
  status: WorkOrderStatus;
  items: WorkOrder[];
}

export interface CodeLabel {
  code: string;
  label: string;
}

export interface DashboardQuery {
  from?: string;
  to?: string;
  communityId?: number;
  buildingId?: number;
  buildingName?: string;
  teamId?: number;
  staffId?: number;
  staffName?: string;
  category?: string;
  urgency?: string;
  granularity?: 'DAY' | 'WEEK' | 'MONTH';
}

export interface DashboardOverview {
  range: { from: string; to: string };
  kpi: Record<string, number>;
}

export interface DashboardEfficiency {
  range: { from: string; to: string };
  summary: Record<string, number>;
  statusDistribution: Array<{ status: CodeLabel; count: number }>;
}

export interface DashboardQuality {
  range: { from: string; to: string };
  summary: Record<string, number>;
  starDistribution: Array<{ star: number; count: number }>;
  tagDistribution: Array<{ tagName: string; count: number }>;
}

export interface DashboardOwnerEngagement {
  range: { from: string; to: string };
  summary: Record<string, number>;
  funnel: Array<{ stage: string; label?: string; count: number }>;
}

export interface DashboardDelivery {
  range: { from: string; to: string };
  summary: Record<string, number>;
  conversion?: Record<string, number>;
}

export interface DashboardRisk {
  range: { from: string; to: string };
  summary: Record<string, number>;
  moduleHeatmap: Array<{ module: CodeLabel; count: number }>;
  highRiskTrend: Array<{ bucket: string; count: number }>;
  failedLoginTrend: Array<{ bucket: string; count: number }>;
}

export interface DashboardStaffBenchmarkItem {
  staffId: number;
  staffName: string;
  assignedCount: number;
  completedCount: number;
  overtimeRate: number;
}

export interface DashboardFunnel {
  range: { from: string; to: string };
  workOrderFunnel: Array<{ stage: string; label?: string; count: number }>;
  feedbackFunnel: Array<{ stage: string; label?: string; count: number }>;
}

export interface SupervisionTask {
  id: number;
  sourceWorkOrderId: number;
  triggerType: string;
  assigneeId?: number;
  assigneeName?: string;
  dueAt: string;
  resultText?: string;
  status: 'PENDING' | 'COMPLETED';
  createdAt: string;
}

export interface SupervisionResultRequest {
  operatorId: number;
  resultText: string;
}

export interface ImSession {
  id: number;
  workOrderId: number;
  status: ImSessionStatus;
  createdAt: string;
  updatedAt: string;
}

export interface ImMessage {
  id: number;
  sessionId: number;
  senderId: number;
  senderName?: string;
  msgType: 'TEXT' | 'IMAGE' | 'FILE';
  content: string;
  filteredContent?: string;
  isBlocked: boolean;
  createdAt: string;
}

export interface ImMessageRead {
  id: number;
  sessionId: number;
  messageId: number;
  userId: number;
  readAt: string;
}

export interface ImUnreadCount {
  sessionId: number;
  unreadCount: number;
}

export interface ImNotification {
  id: number;
  type: string;
  title: string;
  content: string;
  workOrderId?: number;
  isRead: boolean;
  createdAt: string;
}

export interface EvidenceExport {
  id: number;
  workOrderId: number;
  operatorId: number;
  exportScope: string;
  fileUrl: string;
  exportStatus: 'PENDING' | 'PROCESSING' | 'SUCCESS' | 'FAILED';
  errorMessage?: string;
  fileSize?: number;
  finishedAt?: string;
  createdAt: string;
}

export interface AlertEvent {
  id: number;
  workOrderId: number;
  alertType: string;
  thresholdMinutes: number;
  triggeredAt: string;
  status: 'PENDING' | 'SENT' | 'ACKNOWLEDGED';
  createdAt: string;
}

export interface NoticeReader {
  userId: number;
  userName: string;
  mobile: string;
  receiptType: NoticeReceiptType;
  ackAt?: string;
  readAt?: string;
}

export interface NoticeReaderPage {
  page: number;
  size: number;
  total: number;
  items: NoticeReader[];
}

export interface NoticeStats {
  readCount: number;
  ackCount: number;
}

export interface OwnerFeedbackItem {
  id: number;
  feedbackNo: string;
  ownerId: number;
  ownerName?: string;
  ownerMobile?: string;
  typeCode: 'COMPLAINT' | 'SUGGESTION' | 'REPORT' | 'PRAISE';
  subTypeCode?: string;
  title: string;
  contentText: string;
  locationText?: string;
  anonymousFlag: boolean;
  confidentialFlag: boolean;
  mediaUrls: string[];
  expectedTimeCode: string;
  urgencyCode: 'NORMAL' | 'URGENT' | 'VERY_URGENT';
  statusCode: 'PENDING' | 'ACCEPTED' | 'PROCESSING' | 'REPLIED' | 'CLOSED' | 'REJECTED';
  assigneeId?: number;
  assigneeName?: string;
  urgeCount: number;
  lastUrgeAt?: string;
  replyText?: string;
  replyPrivateFlag?: boolean;
  rejectReason?: string;
  evaluateStar?: number;
  evaluateText?: string;
  evaluatedAt?: string;
  createdAt: string;
  updatedAt: string;
}

export interface OwnerFeedbackDetail extends OwnerFeedbackItem {
  progressList: Array<{
    id: number;
    actionType: string;
    operatorId?: number;
    operatorName?: string;
    contentText?: string;
    attachments?: string[];
    createdAt: string;
  }>;
}

export interface ShiftDefinitionItem {
  id: number;
  shiftCode: string;
  shiftName: string;
  startTime?: string;
  endTime?: string;
  restDay: boolean;
  enabled: boolean;
  sortNo: number;
  createdAt: string;
}

export interface ShiftTemplateItem {
  id: number;
  templateName: string;
  descriptionText?: string;
  contentJson: string;
  enabled: boolean;
  createdAt: string;
}

export interface ScheduleRuleItem {
  id: number;
  maxWeeklyMinutes: number;
  maxConsecutiveWorkDays: number;
  minShiftIntervalMinutes: number;
  allowHolidayAutoSkip: boolean;
}

export interface HolidayItem {
  id: number;
  holidayDate: string;
  holidayName: string;
  holidayType: string;
  enabled: boolean;
}

export interface ScheduleCalendarItem {
  id: number;
  staffId: number;
  staffName: string;
  scheduleDate: string;
  shiftId: number;
  shiftName: string;
  locked: boolean;
  status: string;
  overtimeMinutes: number;
  noteText?: string;
}

export interface ShiftSwapRequestItem {
  id: number;
  fromStaffId: number;
  toStaffId: number;
  fromScheduleId: number;
  toScheduleId: number;
  reasonText?: string;
  status: string;
  reviewerId?: number;
  reviewedAt?: string;
  createdAt: string;
}

export interface AttendanceRecordItem {
  id: number;
  staffId: number;
  scheduleId?: number;
  attendanceDate: string;
  checkInAt?: string;
  checkOutAt?: string;
  checkInLocation?: string;
  checkOutLocation?: string;
  status: string;
  abnormalReason?: string;
  workMinutes: number;
  overtimeMinutes: number;
}

export interface LeaveRequestItem {
  id: number;
  staffId: number;
  leaveType: string;
  startAt: string;
  endAt: string;
  reasonText?: string;
  status: string;
  reviewerId?: number;
  reviewedAt?: string;
  createdAt: string;
}

export interface ReminderItem {
  id: number;
  userId: number;
  remindType: string;
  title: string;
  contentText: string;
  refType?: string;
  refId?: number;
  readFlag: boolean;
  readAt?: string;
  createdAt: string;
}

export interface VehicleItem {
  id: number;
  ownerId: number;
  plateNo: string;
  plateType?: 'NORMAL' | 'NEW_ENERGY' | string;
  brand?: string;
  model?: string;
  color?: string;
  houseNo?: string;
  photoUrl?: string;
  status: 'PENDING' | 'APPROVED' | 'REJECTED' | 'PENDING_MATERIAL';
  auditRemark?: string;
  boundSpaceId?: number;
  deleted: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface ParkingSpaceItem {
  id: number;
  spaceCode: string;
  areaName?: string;
  areaBuilding?: string;
  areaFloor?: string;
  areaZone?: string;
  spaceType: 'FIXED' | 'TEMP';
  status: 'VACANT' | 'OCCUPIED' | 'RESERVED' | string;
  ownerId?: number;
  currentVehicleId?: number;
  expireAt?: string;
  remark?: string;
  createdAt: string;
  updatedAt: string;
}

export interface ParkingReservationItem {
  id: number;
  ownerId: number;
  ownerName?: string;
  ownerMobile?: string;
  vehicleId?: number;
  plateNo?: string;
  spaceId?: number;
  reserveStartAt: string;
  reserveEndAt: string;
  status: string;
  noteText?: string;
  createdAt: string;
}

export interface ParkingRecordItem {
  id: number;
  ownerId?: number;
  vehicleId?: number;
  plateNo: string;
  spaceId?: number;
  entryAt: string;
  exitAt?: string;
  durationMinutes: number;
  feeAmount: number;
  payStatus: 'UNPAID' | 'PAID';
  createdAt: string;
}

export interface ParkingFeeOrderItem {
  id: number;
  orderNo: string;
  ownerId: number;
  vehicleId?: number;
  orderType: 'TEMP' | 'MONTHLY' | 'VIP' | string;
  amount: number;
  status: 'UNPAID' | 'PAID';
  dueAt?: string;
  paidAt?: string;
  remark?: string;
  createdAt: string;
}

export interface VehicleAlertItem {
  id: number;
  alertType: string;
  plateNo: string;
  ownerId?: number;
  vehicleId?: number;
  spaceId?: number;
  alertLevel: string;
  status: string;
  detailText?: string;
  handledBy?: number;
  handledAt?: string;
  createdAt: string;
}

export interface ParkingFeeRuleItem {
  id: number;
  ruleName: string;
  ruleType: string;
  priceAmount: number;
  unitText?: string;
  enabled: boolean;
  remark?: string;
  createdAt: string;
  updatedAt: string;
}

export interface ParkingDiscountCampaignItem {
  id: number;
  campaignName: string;
  discountType: string;
  discountValue: number;
  minAmount?: number;
  startAt: string;
  endAt: string;
  enabled: boolean;
  remark?: string;
  createdAt: string;
  updatedAt: string;
}

export interface ParkingFinanceSummary {
  from: string;
  to: string;
  orderCount: number;
  paidOrderCount: number;
  totalIncome: number;
  unpaidAmount: number;
  orderTypeCount: Record<string, number>;
}

export type RevenueBusinessType = 'ADVERTISING' | 'VENUE_RENT';

export interface RevenueProjectItem {
  id: number;
  projectName: string;
  businessType: RevenueBusinessType | string;
  buildingName?: string;
  areaName?: string;
  ownerUserId?: number;
  status: 'ENABLED' | 'DISABLED' | string;
  remark?: string;
  createdAt: string;
  updatedAt: string;
}

export interface RevenueResourcePointItem {
  id: number;
  projectId: number;
  pointCode: string;
  pointName?: string;
  locationText?: string;
  specText?: string;
  unitPrice?: number;
  pricingStrategy?: string;
  rentableStatus: 'AVAILABLE' | 'RENTED' | 'DISABLED' | string;
  status: 'ENABLED' | 'DISABLED' | string;
  createdAt: string;
  updatedAt: string;
}

export interface RevenueContractItem {
  id: number;
  contractNo: string;
  partyName: string;
  businessType: RevenueBusinessType | string;
  projectId: number;
  resourcePointId?: number;
  startDate: string;
  endDate: string;
  billingCycle: 'MONTH' | 'QUARTER' | string;
  amountRule: 'FIXED' | 'FLOAT' | string;
  amountValue: number;
  status: 'DRAFT' | 'ACTIVE' | 'TERMINATED' | string;
  activatedAt?: string;
  terminatedAt?: string;
  remark?: string;
  createdAt: string;
  updatedAt: string;
}

export interface RevenueReceivableItem {
  id: number;
  contractId: number;
  projectId: number;
  businessType: RevenueBusinessType | string;
  periodYear: number;
  periodMonth: number;
  periodStartDate: string;
  periodEndDate: string;
  dueDate?: string;
  receivableAmount: number;
  receivedAmount: number;
  status: 'PENDING' | 'PARTIAL' | 'PAID' | 'CANCELLED' | string;
  createdAt: string;
  updatedAt: string;
}

export interface RevenueReceiptItem {
  id: number;
  contractId: number;
  projectId: number;
  businessType: RevenueBusinessType | string;
  receivableId?: number;
  periodYear: number;
  periodMonth: number;
  receiptDate: string;
  amount: number;
  payMethod?: string;
  voucherNo?: string;
  remark?: string;
  createdAt: string;
  updatedAt: string;
}

export interface RevenueStatsOverview {
  caliber: 'RECEIVED' | string;
  year: number;
  month?: number;
  currentPeriodReceived: number;
  yearAccumulatedReceived: number;
  yoyRate?: number;
  momRate?: number;
  targetRate?: number;
}

export interface RevenueStatsTrend {
  caliber: 'RECEIVED' | string;
  granularity: 'MONTH' | 'YEAR' | string;
  items: Array<{
    year: number;
    month?: number;
    label: string;
    receivedAmount: number;
  }>;
}

export interface RevenueStatsByBusiness {
  caliber: 'RECEIVED' | string;
  year: number;
  month?: number;
  items: Array<{
    businessType: RevenueBusinessType | string;
    businessLabel: string;
    receivedAmount: number;
    ratio: number;
  }>;
}

export interface RevenueStatsProjectRank {
  caliber: 'RECEIVED' | string;
  year: number;
  month?: number;
  topN: number;
  items: Array<{
    rank: number;
    projectId: number;
    projectName: string;
    areaName?: string;
    buildingName?: string;
    receivedAmount: number;
  }>;
}

export type AiProviderCode = 'OPENAI' | 'MINIMAX';

export interface AiProviderConfig {
  id: number;
  providerCode: AiProviderCode;
  baseUrl: string;
  modelName: string;
  apiKeyConfigured: boolean;
  enabled: boolean;
  active: boolean;
  remark?: string;
  createdAt: string;
  updatedAt: string;
}

export interface AiProviderConfigSaveRequest {
  providerCode: AiProviderCode;
  baseUrl: string;
  modelName: string;
  apiKey?: string;
  enabled?: boolean;
  active?: boolean;
  remark?: string;
}

export interface AiChatRequest {
  providerCode?: AiProviderCode;
  prompt: string;
  temperature?: number;
  maxTokens?: number;
}

export interface AiChatResponse {
  providerCode: AiProviderCode;
  modelName: string;
  content: string;
  usedAt: string;
}

export interface AiSummaryRecord {
  id: number;
  moduleCode: string;
  moduleName: string;
  providerCode?: string;
  modelName?: string;
  prompt?: string;
  content: string;
  filtersJson?: string;
  createdAt: string;
  updatedAt: string;
}

export interface AiSummaryRecordSaveRequest {
  moduleCode: string;
  moduleName: string;
  providerCode?: string;
  modelName?: string;
  prompt?: string;
  content: string;
  filtersJson?: string;
}
