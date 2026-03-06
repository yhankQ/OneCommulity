import type {
  DashboardDelivery,
  DashboardEfficiency,
  DashboardFunnel,
  DashboardOverview,
  DashboardOwnerEngagement,
  DashboardQuality,
  DashboardRisk,
  DashboardStaffBenchmarkItem,
  WorkOrder,
  WorkOrderCategory,
} from '../api/types';

type WorkOrderKanbanPayload = {
  rangeText: string;
  category?: WorkOrderCategory;
  minStar?: number;
  maxStar?: number;
  keyword?: string;
  summary: { pendingCount: number; inProgressCount: number; overdueCount: number; todayClosedCount: number };
  board: { pending: WorkOrder[]; inProgress: WorkOrder[]; resolved: WorkOrder[] };
  ratios: { pendingRatio: number; inProgressRatio: number; resolvedRatio: number };
  overdueInBoard: number;
};

type DashboardPayload = {
  rangeText: string;
  buildingName?: string;
  staffName?: string;
  overview: DashboardOverview;
  efficiency: DashboardEfficiency;
  quality: DashboardQuality;
  owner: DashboardOwnerEngagement;
  delivery: DashboardDelivery;
  risk: DashboardRisk;
  staffRows: DashboardStaffBenchmarkItem[];
  funnel: DashboardFunnel;
};

type FeedbackSummaryPayload = {
  filters: {
    status?: string;
    type?: string;
    urgency?: string;
    keyword?: string;
    location?: string;
    quickFilter?: string;
  };
  listSample: unknown[];
  summary: Record<string, unknown>;
  trend: unknown[];
  distribution: unknown[];
  hotspots: unknown[];
  benchmark: unknown[];
};

type AuditSummaryPayload = {
  filters: {
    from?: string;
    to?: string;
    module?: string;
    result?: string;
    riskLevel?: string;
    keyword?: string;
  };
  summary: Record<string, unknown>;
  eventsSample: unknown[];
  loginSample: unknown[];
  alertsSample: unknown[];
};

function toJson(data: unknown) {
  return JSON.stringify(data ?? null, null, 2);
}

export function sanitizeAiSummaryContent(content?: string) {
  const raw = String(content || '');
  if (!raw) return '';
  return raw
    .replace(/<think\b[^>]*>[\s\S]*?<\/think>/gi, '')
    .replace(/<think\b[^>]*>[\s\S]*$/gi, '')
    .replace(/<\/think>/gi, '')
    .trim();
}

export function buildDashboardAiSummaryPrompt(payload: DashboardPayload) {
  return `你是物业运营分析助手。基于下面数据输出中文 Markdown。
输出结构（简短）：
1) 本期总览
2) 关键问题（最多4条，含“推断原因”）
3) 行动建议（本周立即做 / 本月优化）
4) 管理层摘要（<=100字）
筛选：
- 时间范围: ${payload.rangeText}
- 楼栋名称: ${payload.buildingName ?? '-'}
- 员工名称: ${payload.staffName ?? '-'}

数据:
## overview
${toJson(payload.overview)}

## efficiency
${toJson(payload.efficiency)}

## quality
${toJson(payload.quality)}

## owner
${toJson(payload.owner)}

## delivery
${toJson(payload.delivery)}

## risk
${toJson(payload.risk)}

## staff benchmark
${toJson(payload.staffRows)}

## funnel
${toJson(payload.funnel)}
`;
}

export function buildWorkOrderKanbanAiSummaryPrompt(payload: WorkOrderKanbanPayload) {
  const samplePending = payload.board.pending.slice(0, 8);
  const sampleInProgress = payload.board.inProgress.slice(0, 8);
  const sampleResolved = payload.board.resolved.slice(0, 8);

  return `你是物业工单运营助手。基于看板数据输出中文 Markdown。
输出结构（简短）：
1) 看板态势（待处理/处理中/已解决/逾期）
2) 主要堵点（最多4条）
3) 处置建议（马上做 / 本周做）
4) 值班简报（<=80字）
筛选：
- 时间范围: ${payload.rangeText}
- 类型: ${payload.category ?? '全部'}
- 评分范围: ${payload.minStar ?? '-'} ~ ${payload.maxStar ?? '-'}
- 关键词: ${payload.keyword || '-'}

汇总指标:
${toJson({
  summary: payload.summary,
  ratios: payload.ratios,
  overdueInBoard: payload.overdueInBoard,
})}

样本工单:
## pending(sample)
${toJson(samplePending)}

## inProgress(sample)
${toJson(sampleInProgress)}

## resolved(sample)
${toJson(sampleResolved)}
`;
}

export function buildFeedbackAiSummaryPrompt(payload: FeedbackSummaryPayload) {
  return `你是投诉分析助手。基于数据输出中文 Markdown。
输出结构（简短）：态势、问题(<=4)、建议(今天/本周)、管理层摘要(<=80字)。
筛选：
${toJson(payload.filters)}

列表样本:
${toJson(payload.listSample)}

统计:
## summary
${toJson(payload.summary)}
## trend
${toJson(payload.trend)}
## type distribution
${toJson(payload.distribution)}
## hotspots
${toJson(payload.hotspots)}
## staff benchmark
${toJson(payload.benchmark)}
`;
}

export function buildAuditAiSummaryPrompt(payload: AuditSummaryPayload) {
  return `你是风控审计助手。基于日志输出中文 Markdown。
输出结构（简短）：安全总览、风险信号(<=4)、处置建议(立即/长期)、值班简报(<=80字)。
筛选：
${toJson(payload.filters)}

汇总:
${toJson(payload.summary)}

事件样本:
## audit events
${toJson(payload.eventsSample)}
## login events
${toJson(payload.loginSample)}
## risk alerts
${toJson(payload.alertsSample)}
`;
}
