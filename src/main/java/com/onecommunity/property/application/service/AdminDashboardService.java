package com.onecommunity.property.application.service;

import com.onecommunity.property.application.service.dashboard.DashboardLabelMapper;
import com.onecommunity.property.domain.entity.AuditEventEntity;
import com.onecommunity.property.domain.entity.AuthLoginEventEntity;
import com.onecommunity.property.domain.entity.NoticeEntity;
import com.onecommunity.property.domain.entity.NoticeReceiptEntity;
import com.onecommunity.property.domain.entity.OwnerFeedbackEntity;
import com.onecommunity.property.domain.entity.UserEntity;
import com.onecommunity.property.domain.entity.WorkOrderAppealEntity;
import com.onecommunity.property.domain.entity.WorkOrderAssignmentEntity;
import com.onecommunity.property.domain.entity.WorkOrderEntity;
import com.onecommunity.property.domain.entity.WorkOrderEvalTagEntity;
import com.onecommunity.property.domain.entity.WorkOrderEvalTagRelEntity;
import com.onecommunity.property.domain.entity.WorkOrderEvaluationEntity;
import com.onecommunity.property.domain.entity.WorkOrderProcessLogEntity;
import com.onecommunity.property.domain.model.AssignmentActionType;
import com.onecommunity.property.domain.model.NoticeReceiptType;
import com.onecommunity.property.domain.model.NoticeStatus;
import com.onecommunity.property.domain.model.ProcessActionType;
import com.onecommunity.property.domain.model.WorkOrderCategory;
import com.onecommunity.property.domain.model.WorkOrderStatus;
import com.onecommunity.property.repository.AuditEventRepository;
import com.onecommunity.property.repository.AuthLoginEventRepository;
import com.onecommunity.property.repository.NoticeReceiptRepository;
import com.onecommunity.property.repository.NoticeRepository;
import com.onecommunity.property.repository.OwnerFeedbackRepository;
import com.onecommunity.property.repository.UserRepository;
import com.onecommunity.property.repository.WorkOrderAppealRepository;
import com.onecommunity.property.repository.WorkOrderAssignmentRepository;
import com.onecommunity.property.repository.WorkOrderEvalTagRelRepository;
import com.onecommunity.property.repository.WorkOrderEvalTagRepository;
import com.onecommunity.property.repository.WorkOrderEvaluationRepository;
import com.onecommunity.property.repository.WorkOrderProcessLogRepository;
import com.onecommunity.property.repository.WorkOrderRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

@Service
public class AdminDashboardService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final Duration DEFAULT_RANGE = Duration.ofDays(30);
    private static final Set<WorkOrderStatus> OPEN_STATUS = Set.of(
        WorkOrderStatus.PENDING, WorkOrderStatus.ASSIGNED, WorkOrderStatus.IN_PROGRESS
    );

    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderProcessLogRepository workOrderProcessLogRepository;
    private final WorkOrderAssignmentRepository workOrderAssignmentRepository;
    private final WorkOrderAppealRepository workOrderAppealRepository;
    private final WorkOrderEvaluationRepository workOrderEvaluationRepository;
    private final WorkOrderEvalTagRelRepository workOrderEvalTagRelRepository;
    private final WorkOrderEvalTagRepository workOrderEvalTagRepository;
    private final OwnerFeedbackRepository ownerFeedbackRepository;
    private final NoticeRepository noticeRepository;
    private final NoticeReceiptRepository noticeReceiptRepository;
    private final AuditEventRepository auditEventRepository;
    private final AuthLoginEventRepository authLoginEventRepository;
    private final UserRepository userRepository;
    private final DashboardLabelMapper labelMapper;

    public AdminDashboardService(
        WorkOrderRepository workOrderRepository,
        WorkOrderProcessLogRepository workOrderProcessLogRepository,
        WorkOrderAssignmentRepository workOrderAssignmentRepository,
        WorkOrderAppealRepository workOrderAppealRepository,
        WorkOrderEvaluationRepository workOrderEvaluationRepository,
        WorkOrderEvalTagRelRepository workOrderEvalTagRelRepository,
        WorkOrderEvalTagRepository workOrderEvalTagRepository,
        OwnerFeedbackRepository ownerFeedbackRepository,
        NoticeRepository noticeRepository,
        NoticeReceiptRepository noticeReceiptRepository,
        AuditEventRepository auditEventRepository,
        AuthLoginEventRepository authLoginEventRepository,
        UserRepository userRepository,
        DashboardLabelMapper labelMapper
    ) {
        this.workOrderRepository = workOrderRepository;
        this.workOrderProcessLogRepository = workOrderProcessLogRepository;
        this.workOrderAssignmentRepository = workOrderAssignmentRepository;
        this.workOrderAppealRepository = workOrderAppealRepository;
        this.workOrderEvaluationRepository = workOrderEvaluationRepository;
        this.workOrderEvalTagRelRepository = workOrderEvalTagRelRepository;
        this.workOrderEvalTagRepository = workOrderEvalTagRepository;
        this.ownerFeedbackRepository = ownerFeedbackRepository;
        this.noticeRepository = noticeRepository;
        this.noticeReceiptRepository = noticeReceiptRepository;
        this.auditEventRepository = auditEventRepository;
        this.authLoginEventRepository = authLoginEventRepository;
        this.userRepository = userRepository;
        this.labelMapper = labelMapper;
    }

    public Map<String, Object> overview(Instant from, Instant to, Long buildingId, String buildingName, Long staffId, String staffName, String category, String urgency) {
        DateRange range = normalizeRange(from, to);
        List<WorkOrderEntity> workOrders = queryWorkOrders(range, buildingId, buildingName, staffId, staffName, category);
        List<OwnerFeedbackEntity> feedback = queryFeedback(range, buildingName, staffId, staffName, urgency);
        List<NoticeReceiptEntity> receipts = noticeReceiptRepository.findByCreatedAtBetween(range.from(), range.to());
        List<AuditEventEntity> events = auditEventRepository.findByCreatedAtBetween(range.from(), range.to());
        long ownerTotal = userRepository.findByRoleInOrderByCreatedAtDesc(List.of("OWNER")).size();
        long readUsers = receipts.stream().filter(x -> x.getReceiptType() == NoticeReceiptType.READ).map(NoticeReceiptEntity::getUserId).distinct().count();
        return Map.of(
            "range", range.toMap(),
            "kpi", Map.of(
                "workOrderTotal", workOrders.size(),
                "workOrderOpen", workOrders.stream().filter(x -> OPEN_STATUS.contains(x.getStatus())).count(),
                "feedbackTotal", feedback.size(),
                "ownerDau", calcDau(workOrders, feedback),
                "ownerWau", calcWau(workOrders, feedback),
                "noticeReadRate", ratio(readUsers, ownerTotal),
                "highRiskCount", events.stream().filter(x -> isHighRisk(x.getRiskLevel())).count(),
                "failedLoginCount", authLoginEventRepository.countByResultAndCreatedAtBetween("FAIL", range.from(), range.to())
            )
        );
    }

    public Map<String, Object> efficiency(Instant from, Instant to, Long buildingId, String buildingName, Long staffId, String staffName, String category) {
        DateRange range = normalizeRange(from, to);
        List<WorkOrderEntity> rows = queryWorkOrders(range, buildingId, buildingName, staffId, staffName, category);
        Map<Long, List<WorkOrderProcessLogEntity>> logs = queryLogs(rows);
        Map<Long, List<WorkOrderAssignmentEntity>> assignments = queryAssignments(rows);
        Set<Long> appeals = queryAppeals(rows);
        List<Long> response = new ArrayList<>();
        List<Long> resolve = new ArrayList<>();
        long overtime = 0;
        long reopen = 0;
        long unclaimed15m = 0;
        Instant now = Instant.now();
        for (WorkOrderEntity row : rows) {
            long r = firstResponseMinutes(row, logs.getOrDefault(row.getId(), List.of()));
            if (r >= 0) response.add(r);
            long c = resolveMinutes(row);
            if (c >= 0) resolve.add(c);
            if (isOvertime(row, now)) overtime++;
            if (logs.getOrDefault(row.getId(), List.of()).stream().anyMatch(x -> x.getActionType() == ProcessActionType.REOPEN)) reopen++;
            List<WorkOrderAssignmentEntity> assigns = assignments.getOrDefault(row.getId(), List.of());
            Instant firstAssign = assigns.stream().filter(x -> x.getActionType() == AssignmentActionType.ASSIGN)
                .map(WorkOrderAssignmentEntity::getActionAt).min(Instant::compareTo).orElse(null);
            if (firstAssign != null) {
                boolean claimedIn15 = assigns.stream().filter(x -> x.getActionType() == AssignmentActionType.CLAIM)
                    .anyMatch(x -> Duration.between(firstAssign, x.getActionAt()).toMinutes() <= 15);
                if (!claimedIn15) unclaimed15m++;
            }
        }
        Map<String, Long> status = rows.stream().collect(Collectors.groupingBy(x -> x.getStatus().name(), Collectors.counting()));
        return Map.of(
            "range", range.toMap(),
            "summary", Map.of(
                "total", rows.size(),
                "responseP50Minutes", percentile(response, 50),
                "responseP90Minutes", percentile(response, 90),
                "resolveP50Minutes", percentile(resolve, 50),
                "resolveP90Minutes", percentile(resolve, 90),
                "overtimeRate", ratio(overtime, rows.size()),
                "reopenRate", ratio(reopen, rows.size()),
                "appealRate", ratio(appeals.size(), rows.size()),
                "assignUnclaimed15mRate", ratio(unclaimed15m, rows.size())
            ),
            "statusDistribution", status.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(e -> Map.of("status", labelMapper.workOrderStatus(e.getKey()), "count", e.getValue()))
                .toList()
        );
    }

    public Map<String, Object> quality(Instant from, Instant to, Long buildingId, String buildingName, Long staffId, String staffName, String category) {
        DateRange range = normalizeRange(from, to);
        Map<Long, WorkOrderEntity> woMap = queryWorkOrders(range, buildingId, buildingName, staffId, staffName, category).stream()
            .collect(Collectors.toMap(WorkOrderEntity::getId, Function.identity()));
        List<WorkOrderEvaluationEntity> evals = workOrderEvaluationRepository.findAll().stream()
            .filter(x -> inRange(x.getCreatedAt(), range))
            .filter(x -> woMap.containsKey(x.getWorkOrderId()))
            .toList();
        Map<Integer, Long> starDist = evals.stream().collect(Collectors.groupingBy(WorkOrderEvaluationEntity::getStar, Collectors.counting()));
        long bad = evals.stream().filter(x -> x.getStar() <= 2).count();
        Map<Long, WorkOrderEvalTagEntity> tags = workOrderEvalTagRepository.findAll().stream().collect(Collectors.toMap(WorkOrderEvalTagEntity::getId, Function.identity()));
        List<WorkOrderEvalTagRelEntity> rels = evals.isEmpty() ? List.of()
            : workOrderEvalTagRelRepository.findByEvaluationIdIn(evals.stream().map(WorkOrderEvaluationEntity::getId).toList());
        Map<String, Long> tagDist = rels.stream().map(x -> tags.get(x.getTagId())).filter(x -> x != null)
            .collect(Collectors.groupingBy(WorkOrderEvalTagEntity::getTagName, Collectors.counting()));
        return Map.of(
            "range", range.toMap(),
            "summary", Map.of("evaluationCount", evals.size(), "averageStar", round(evals.stream().mapToInt(WorkOrderEvaluationEntity::getStar).average().orElse(0)), "badReviewRate", ratio(bad, evals.size())),
            "starDistribution", List.of(1, 2, 3, 4, 5).stream().map(s -> Map.of("star", s, "count", starDist.getOrDefault(s, 0L))).toList(),
            "tagDistribution", tagDist.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue(), a.getValue())).limit(10).map(e -> Map.of("tagName", e.getKey(), "count", e.getValue())).toList()
        );
    }

    public Map<String, Object> ownerEngagement(Instant from, Instant to, String urgency) {
        DateRange range = normalizeRange(from, to);
        List<OwnerFeedbackEntity> rows = queryFeedback(range, null, null, null, urgency);
        long accepted = rows.stream().filter(x -> !"PENDING".equals(x.getStatusCode())).count();
        long replied = rows.stream().filter(x -> List.of("REPLIED", "CLOSED").contains(x.getStatusCode())).count();
        long evaluated = rows.stream().filter(x -> x.getEvaluatedAt() != null).count();
        return Map.of(
            "range", range.toMap(),
            "summary", Map.of("ownerDau", calcDau(List.of(), rows), "ownerWau", calcWau(List.of(), rows), "averageUrgeCount", round(rows.stream().mapToInt(x -> x.getUrgeCount() == null ? 0 : x.getUrgeCount()).average().orElse(0))),
            "funnel", List.of(
                Map.of("stage", "CREATE", "label", "发起反馈", "count", rows.size()),
                Map.of("stage", "ACCEPTED", "label", "已受理", "count", accepted),
                Map.of("stage", "REPLIED", "label", "已回复", "count", replied),
                Map.of("stage", "EVALUATED", "label", "已评价", "count", evaluated)
            )
        );
    }

    public Map<String, Object> delivery(Instant from, Instant to, Long buildingId, String buildingName) {
        DateRange range = normalizeRange(from, to);
        List<NoticeEntity> notices = noticeRepository.findAll().stream().filter(x -> inRange(x.getCreatedAt(), range)).toList();
        List<NoticeReceiptEntity> receipts = noticeReceiptRepository.findByCreatedAtBetween(range.from(), range.to());
        long ownerTotal = userRepository.findByRoleInOrderByCreatedAtDesc(List.of("OWNER")).size();
        long readUsers = receipts.stream().filter(x -> x.getReceiptType() == NoticeReceiptType.READ).map(NoticeReceiptEntity::getUserId).distinct().count();
        long ackUsers = receipts.stream().filter(x -> x.getReceiptType() == NoticeReceiptType.ACK).map(NoticeReceiptEntity::getUserId).distinct().count();
        return Map.of(
            "range", range.toMap(),
            "summary", Map.of(
                "publishedNoticeCount", notices.stream().filter(x -> x.getStatus() == NoticeStatus.PUBLISHED).count(),
                "readRate", ratio(readUsers, ownerTotal),
                "ackRate", ratio(ackUsers, ownerTotal),
                "unreadUserScale", Math.max(ownerTotal - readUsers, 0)
            )
        );
    }

    public Map<String, Object> risk(Instant from, Instant to, String granularity) {
        DateRange range = normalizeRange(from, to);
        List<AuditEventEntity> events = auditEventRepository.findByCreatedAtBetween(range.from(), range.to());
        List<AuthLoginEventEntity> logins = authLoginEventRepository.findByCreatedAtBetween(range.from(), range.to());
        String g = normalizeGranularity(granularity);
        Map<String, Long> moduleCount = events.stream().collect(Collectors.groupingBy(AuditEventEntity::getModule, Collectors.counting()));
        Map<String, Long> highRiskTrend = events.stream().filter(x -> isHighRisk(x.getRiskLevel())).collect(Collectors.groupingBy(x -> bucket(x.getCreatedAt(), g), Collectors.counting()));
        Map<String, Long> failedLoginTrend = logins.stream().filter(x -> "FAIL".equals(x.getResult())).collect(Collectors.groupingBy(x -> bucket(x.getCreatedAt(), g), Collectors.counting()));
        return Map.of(
            "range", range.toMap(),
            "summary", Map.of(
                "highRiskCount", events.stream().filter(x -> isHighRisk(x.getRiskLevel())).count(),
                "sensitiveActionCount", auditEventRepository.countByActionInAndCreatedAtBetween(List.of("DELETE", "EXPORT"), range.from(), range.to()),
                "failedLoginCount", logins.stream().filter(x -> "FAIL".equals(x.getResult())).count()
            ),
            "moduleHeatmap", moduleCount.entrySet().stream().sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .map(e -> Map.of("module", labelMapper.auditModule(e.getKey()), "count", e.getValue())).toList(),
            "highRiskTrend", trend(highRiskTrend),
            "failedLoginTrend", trend(failedLoginTrend)
        );
    }

    public List<Map<String, Object>> staffBenchmark(Instant from, Instant to, Long buildingId, String buildingName, Long staffId, String staffName, String category) {
        DateRange range = normalizeRange(from, to);
        List<WorkOrderEntity> rows = queryWorkOrders(range, buildingId, buildingName, staffId, staffName, category);
        List<Long> ids = rows.stream().map(WorkOrderEntity::getId).toList();
        List<WorkOrderAssignmentEntity> assignments = ids.isEmpty() ? List.of() : workOrderAssignmentRepository.findByWorkOrderIdIn(ids);
        Map<Long, Long> assigned = assignments.stream().filter(x -> x.getActionType() == AssignmentActionType.ASSIGN)
            .collect(Collectors.groupingBy(WorkOrderAssignmentEntity::getToUserId, Collectors.counting()));
        Map<Long, List<WorkOrderEntity>> completed = rows.stream().filter(x -> x.getCompletedBy() != null).collect(Collectors.groupingBy(WorkOrderEntity::getCompletedBy));
        Set<Long> staffIds = new java.util.HashSet<>();
        staffIds.addAll(assigned.keySet());
        staffIds.addAll(completed.keySet());
        Map<Long, UserEntity> staffMap = userRepository.findAllById(staffIds).stream().collect(Collectors.toMap(UserEntity::getId, Function.identity()));
        List<Map<String, Object>> result = new ArrayList<>();
        for (Long id : staffIds) {
            List<WorkOrderEntity> completedRows = completed.getOrDefault(id, List.of());
            long overtime = completedRows.stream().filter(x -> isOvertime(x, Instant.now())).count();
            result.add(Map.of("staffId", id, "staffName", staffMap.get(id) == null ? "员工#" + id : staffMap.get(id).getName(), "assignedCount", assigned.getOrDefault(id, 0L), "completedCount", (long) completedRows.size(), "overtimeRate", ratio(overtime, completedRows.size())));
        }
        result.sort((a, b) -> Long.compare(((Number) b.get("completedCount")).longValue(), ((Number) a.get("completedCount")).longValue()));
        return result;
    }

    public Map<String, Object> funnel(Instant from, Instant to, Long buildingId, String buildingName, Long staffId, String staffName, String category, String urgency) {
        DateRange range = normalizeRange(from, to);
        List<WorkOrderEntity> workOrders = queryWorkOrders(range, buildingId, buildingName, staffId, staffName, category);
        List<OwnerFeedbackEntity> feedback = queryFeedback(range, buildingName, staffId, staffName, urgency);
        return Map.of(
            "range", range.toMap(),
            "workOrderFunnel", List.of(
                Map.of("stage", "CREATE", "label", "新建工单", "count", workOrders.size()),
                Map.of("stage", "ASSIGNED", "label", "已指派", "count", workOrders.stream().filter(x -> x.getStatus() != WorkOrderStatus.PENDING).count()),
                Map.of("stage", "IN_PROGRESS", "label", "处理中", "count", workOrders.stream().filter(x -> x.getStatus() == WorkOrderStatus.IN_PROGRESS).count()),
                Map.of("stage", "COMPLETED", "label", "已完成", "count", workOrders.stream().filter(x -> x.getStatus() == WorkOrderStatus.COMPLETED).count()),
                Map.of("stage", "CLOSED", "label", "已关闭", "count", workOrders.stream().filter(x -> x.getStatus() == WorkOrderStatus.CLOSED).count())
            ),
            "feedbackFunnel", List.of(
                Map.of("stage", "CREATE", "label", "发起反馈", "count", feedback.size()),
                Map.of("stage", "ACCEPTED", "label", "已受理", "count", feedback.stream().filter(x -> !"PENDING".equals(x.getStatusCode())).count()),
                Map.of("stage", "REPLIED", "label", "已回复", "count", feedback.stream().filter(x -> List.of("REPLIED", "CLOSED").contains(x.getStatusCode())).count()),
                Map.of("stage", "EVALUATED", "label", "已评价", "count", feedback.stream().filter(x -> x.getEvaluatedAt() != null).count())
            )
        );
    }

    private List<WorkOrderEntity> queryWorkOrders(DateRange range, Long buildingId, String buildingName, Long staffId, String staffName, String category) {
        WorkOrderCategory categoryEnum = null;
        if (category != null && !category.isBlank()) {
            try {
                categoryEnum = WorkOrderCategory.valueOf(category.trim().toUpperCase(Locale.ROOT));
            } catch (Exception ignored) {
                categoryEnum = null;
            }
        }
        String buildingKeyword = normalizeKeyword(buildingName);
        String staffKeyword = normalizeKeyword(staffName);
        Set<Long> ownerIdsByBuilding = resolveOwnerIdsByBuildingKeyword(buildingKeyword);
        Set<Long> staffIdsByName = resolveStaffIdsByKeyword(staffKeyword);
        if (buildingId == null && ownerIdsByBuilding != null && ownerIdsByBuilding.isEmpty() && buildingKeyword != null) {
            return List.of();
        }
        if (staffId == null && staffIdsByName != null && staffIdsByName.isEmpty() && staffKeyword != null) {
            return List.of();
        }
        WorkOrderCategory finalCategoryEnum = categoryEnum;
        Specification<WorkOrderEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), range.from()));
            predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), range.to()));
            if (buildingId != null) predicates.add(cb.equal(root.get("houseId"), buildingId));
            if (buildingKeyword != null) {
                List<Predicate> buildingPredicates = new ArrayList<>();
                if (ownerIdsByBuilding != null && !ownerIdsByBuilding.isEmpty()) {
                    buildingPredicates.add(root.get("ownerId").in(ownerIdsByBuilding));
                }
                buildingPredicates.add(cb.like(cb.lower(root.get("locationText")), "%" + buildingKeyword.toLowerCase(Locale.ROOT) + "%"));
                predicates.add(buildingPredicates.size() == 1
                    ? buildingPredicates.get(0)
                    : cb.or(buildingPredicates.toArray(new Predicate[0])));
            }
            if (staffId != null) {
                predicates.add(cb.or(cb.equal(root.get("acceptedBy"), staffId), cb.equal(root.get("completedBy"), staffId)));
            } else if (staffIdsByName != null && !staffIdsByName.isEmpty()) {
                predicates.add(cb.or(root.get("acceptedBy").in(staffIdsByName), root.get("completedBy").in(staffIdsByName)));
            }
            if (finalCategoryEnum != null) predicates.add(cb.equal(root.get("category"), finalCategoryEnum));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return workOrderRepository.findAll(spec);
    }

    private List<OwnerFeedbackEntity> queryFeedback(DateRange range, String buildingName, Long staffId, String staffName, String urgency) {
        String urgencyCode = urgency == null ? null : urgency.trim().toUpperCase(Locale.ROOT);
        String buildingKeyword = normalizeKeyword(buildingName);
        String staffKeyword = normalizeKeyword(staffName);
        Set<Long> ownerIdsByBuilding = resolveOwnerIdsByBuildingKeyword(buildingKeyword);
        Set<Long> staffIdsByName = resolveStaffIdsByKeyword(staffKeyword);
        if (staffId == null && staffIdsByName != null && staffIdsByName.isEmpty() && staffKeyword != null) {
            return List.of();
        }
        Specification<OwnerFeedbackEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), range.from()));
            predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), range.to()));
            if (buildingKeyword != null) {
                List<Predicate> buildingPredicates = new ArrayList<>();
                if (ownerIdsByBuilding != null && !ownerIdsByBuilding.isEmpty()) {
                    buildingPredicates.add(root.get("ownerId").in(ownerIdsByBuilding));
                }
                buildingPredicates.add(cb.like(cb.lower(root.get("locationText")), "%" + buildingKeyword.toLowerCase(Locale.ROOT) + "%"));
                predicates.add(buildingPredicates.size() == 1
                    ? buildingPredicates.get(0)
                    : cb.or(buildingPredicates.toArray(new Predicate[0])));
            }
            if (staffId != null) {
                predicates.add(cb.equal(root.get("assigneeId"), staffId));
            } else if (staffIdsByName != null && !staffIdsByName.isEmpty()) {
                predicates.add(root.get("assigneeId").in(staffIdsByName));
            }
            if (urgencyCode != null && !urgencyCode.isBlank()) predicates.add(cb.equal(root.get("urgencyCode"), urgencyCode));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return ownerFeedbackRepository.findAll(spec);
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null) {
            return null;
        }
        String trimmed = keyword.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Set<Long> resolveOwnerIdsByBuildingKeyword(String buildingKeyword) {
        if (buildingKeyword == null) {
            return null;
        }
        String normalized = buildingKeyword.toLowerCase(Locale.ROOT);
        return userRepository.findByRoleInOrderByCreatedAtDesc(List.of("OWNER")).stream()
            .filter(user -> {
                String buildings = user.getBuildings();
                return buildings != null && buildings.toLowerCase(Locale.ROOT).contains(normalized);
            })
            .map(UserEntity::getId)
            .collect(Collectors.toSet());
    }

    private Set<Long> resolveStaffIdsByKeyword(String staffKeyword) {
        if (staffKeyword == null) {
            return null;
        }
        String normalized = staffKeyword.toLowerCase(Locale.ROOT);
        return userRepository.findByRoleInOrderByCreatedAtDesc(List.of("ADMIN", "MANAGER", "STAFF")).stream()
            .filter(user -> {
                String name = user.getName() == null ? "" : user.getName().toLowerCase(Locale.ROOT);
                String mobile = user.getMobile() == null ? "" : user.getMobile().toLowerCase(Locale.ROOT);
                return name.contains(normalized) || mobile.contains(normalized);
            })
            .map(UserEntity::getId)
            .collect(Collectors.toSet());
    }

    private Map<Long, List<WorkOrderProcessLogEntity>> queryLogs(List<WorkOrderEntity> rows) {
        if (rows.isEmpty()) return Map.of();
        List<Long> ids = rows.stream().map(WorkOrderEntity::getId).toList();
        return workOrderProcessLogRepository.findByWorkOrderIdInOrderByWorkOrderIdAscCreatedAtAsc(ids).stream()
            .collect(Collectors.groupingBy(WorkOrderProcessLogEntity::getWorkOrderId));
    }

    private Map<Long, List<WorkOrderAssignmentEntity>> queryAssignments(List<WorkOrderEntity> rows) {
        if (rows.isEmpty()) return Map.of();
        List<Long> ids = rows.stream().map(WorkOrderEntity::getId).toList();
        return workOrderAssignmentRepository.findByWorkOrderIdIn(ids).stream().collect(Collectors.groupingBy(WorkOrderAssignmentEntity::getWorkOrderId));
    }

    private Set<Long> queryAppeals(List<WorkOrderEntity> rows) {
        if (rows.isEmpty()) return Set.of();
        List<Long> ids = rows.stream().map(WorkOrderEntity::getId).toList();
        return workOrderAppealRepository.findByWorkOrderIdIn(ids).stream().map(WorkOrderAppealEntity::getWorkOrderId).collect(Collectors.toSet());
    }

    private long firstResponseMinutes(WorkOrderEntity row, List<WorkOrderProcessLogEntity> logs) {
        Instant t = logs.stream().filter(x -> x.getOperatorId() != null && !x.getOperatorId().equals(row.getOwnerId()))
            .filter(x -> x.getActionType() == ProcessActionType.ACCEPT || x.getActionType() == ProcessActionType.PROCESS || x.getActionType() == ProcessActionType.COMPLETE)
            .map(WorkOrderProcessLogEntity::getCreatedAt).min(Comparator.naturalOrder()).orElse(null);
        return t == null ? -1 : Duration.between(row.getCreatedAt(), t).toMinutes();
    }

    private long resolveMinutes(WorkOrderEntity row) {
        Instant doneAt = row.getClosedAt() != null ? row.getClosedAt() : row.getCompletedAt();
        return doneAt == null ? -1 : Duration.between(row.getCreatedAt(), doneAt).toMinutes();
    }

    private boolean isOvertime(WorkOrderEntity row, Instant now) {
        long slaHours = switch (row.getCategory()) {
            case COMPLAINT -> 8L;
            case REPAIR -> 24L;
            case SUGGESTION -> 48L;
            case PRAISE -> 72L;
            case HELP -> 24L;
        };
        Instant deadline = row.getCreatedAt().plus(slaHours, ChronoUnit.HOURS);
        Instant doneAt = row.getClosedAt() != null ? row.getClosedAt() : row.getCompletedAt();
        if (doneAt != null) return doneAt.isAfter(deadline);
        return OPEN_STATUS.contains(row.getStatus()) && now.isAfter(deadline);
    }

    private DateRange normalizeRange(Instant from, Instant to) {
        Instant end = to == null ? Instant.now() : to;
        Instant start = from == null ? end.minus(DEFAULT_RANGE) : from;
        return start.isAfter(end) ? new DateRange(end.minus(DEFAULT_RANGE), end) : new DateRange(start, end);
    }

    private boolean inRange(Instant time, DateRange range) {
        return time != null && !time.isBefore(range.from()) && !time.isAfter(range.to());
    }

    private long calcDau(List<WorkOrderEntity> workOrders, List<OwnerFeedbackEntity> feedback) {
        Instant dayStart = LocalDate.now(ZONE).atStartOfDay(ZONE).toInstant();
        Set<Long> users = new java.util.HashSet<>();
        workOrders.stream().filter(x -> x.getCreatedAt().isAfter(dayStart)).forEach(x -> users.add(x.getOwnerId()));
        feedback.stream().filter(x -> x.getCreatedAt().isAfter(dayStart)).forEach(x -> users.add(x.getOwnerId()));
        return users.size();
    }

    private long calcWau(List<WorkOrderEntity> workOrders, List<OwnerFeedbackEntity> feedback) {
        Instant weekStart = Instant.now().minus(7, ChronoUnit.DAYS);
        Set<Long> users = new java.util.HashSet<>();
        workOrders.stream().filter(x -> x.getCreatedAt().isAfter(weekStart)).forEach(x -> users.add(x.getOwnerId()));
        feedback.stream().filter(x -> x.getCreatedAt().isAfter(weekStart)).forEach(x -> users.add(x.getOwnerId()));
        return users.size();
    }

    private String normalizeGranularity(String granularity) {
        if (granularity == null || granularity.isBlank()) return "DAY";
        String g = granularity.trim().toUpperCase(Locale.ROOT);
        return List.of("DAY", "WEEK", "MONTH").contains(g) ? g : "DAY";
    }

    private String bucket(Instant ts, String granularity) {
        var z = ts.atZone(ZONE);
        if ("MONTH".equals(granularity)) return z.format(DateTimeFormatter.ofPattern("yyyy-MM"));
        if ("WEEK".equals(granularity)) return z.getYear() + "-W" + String.format("%02d", z.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR));
        return z.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }

    private List<Map<String, Object>> trend(Map<String, Long> data) {
        return data.entrySet().stream().sorted(Map.Entry.comparingByKey())
            .map(e -> Map.<String, Object>of("bucket", e.getKey(), "count", e.getValue())).toList();
    }

    private boolean isHighRisk(String riskLevel) {
        return "HIGH".equalsIgnoreCase(riskLevel) || "CRITICAL".equalsIgnoreCase(riskLevel);
    }

    private double percentile(List<Long> values, int p) {
        if (values.isEmpty()) return 0d;
        List<Long> sorted = values.stream().sorted().toList();
        int idx = Math.min(Math.max((int) Math.ceil((p / 100d) * sorted.size()) - 1, 0), sorted.size() - 1);
        return round(sorted.get(idx));
    }

    private double ratio(long n, long d) {
        if (d <= 0) return 0d;
        return round((double) n / d);
    }

    private double round(double v) {
        return Math.round(v * 100d) / 100d;
    }

    private record DateRange(Instant from, Instant to) {
        Map<String, Object> toMap() {
            return Map.of("from", from, "to", to);
        }
    }
}
