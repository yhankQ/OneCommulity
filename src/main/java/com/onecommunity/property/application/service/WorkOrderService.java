package com.onecommunity.property.application.service;

import com.onecommunity.property.application.service.audit.AuditWriteRequest;
import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.AssignRequest;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.controller.dto.ProcessLogCreateRequest;
import com.onecommunity.property.controller.dto.WorkOrderCreateRequest;
import com.onecommunity.property.controller.dto.WorkOrderEvalTagResponse;
import com.onecommunity.property.controller.dto.WorkOrderEvaluationDetailResponse;
import com.onecommunity.property.domain.entity.AlertEventEntity;
import com.onecommunity.property.domain.entity.SupervisionTaskEntity;
import com.onecommunity.property.domain.entity.WorkOrderAppealEntity;
import com.onecommunity.property.domain.entity.WorkOrderAssignmentEntity;
import com.onecommunity.property.domain.entity.WorkOrderEntity;
import com.onecommunity.property.domain.entity.WorkOrderEvalTagEntity;
import com.onecommunity.property.domain.entity.WorkOrderEvalTagRelEntity;
import com.onecommunity.property.domain.entity.WorkOrderEvaluationEntity;
import com.onecommunity.property.domain.entity.WorkOrderProcessLogEntity;
import com.onecommunity.property.domain.model.AppealStatus;
import com.onecommunity.property.domain.model.AssignmentActionType;
import com.onecommunity.property.domain.model.ProcessActionType;
import com.onecommunity.property.domain.model.WorkOrderCategory;
import com.onecommunity.property.domain.model.WorkOrderStatus;
import com.onecommunity.property.infrastructure.push.WsNotifier;
import com.onecommunity.property.repository.AlertEventRepository;
import com.onecommunity.property.repository.EvidenceExportRepository;
import com.onecommunity.property.repository.ImMessageReadRepository;
import com.onecommunity.property.repository.ImMessageRepository;
import com.onecommunity.property.repository.ImSessionRepository;
import com.onecommunity.property.repository.SupervisionTaskRepository;
import com.onecommunity.property.repository.UserRepository;
import com.onecommunity.property.repository.WorkOrderAttachmentRepository;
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
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class WorkOrderService {

    private static final Duration EVALUATION_EDIT_WINDOW = Duration.ofHours(24);
    private static final DateTimeFormatter WORK_ORDER_CODE_FORMATTER =
        DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(ZoneId.systemDefault());
    private static final Pattern ATTACHMENT_ID_PATTERN = Pattern.compile("/attachments/(\\d+)/content", Pattern.CASE_INSENSITIVE);

    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderAssignmentRepository assignmentRepository;
    private final WorkOrderProcessLogRepository processLogRepository;
    private final WorkOrderEvaluationRepository evaluationRepository;
    private final WorkOrderAppealRepository appealRepository;
    private final SupervisionTaskRepository supervisionTaskRepository;
    private final AlertEventRepository alertEventRepository;
    private final ImService imService;
    private final WsNotifier wsNotifier;
    private final WorkOrderAttachmentService workOrderAttachmentService;
    private final WorkOrderEvalTagRepository workOrderEvalTagRepository;
    private final WorkOrderEvalTagRelRepository workOrderEvalTagRelRepository;
    private final WorkOrderAttachmentRepository workOrderAttachmentRepository;
    private final ImSessionRepository imSessionRepository;
    private final ImMessageRepository imMessageRepository;
    private final ImMessageReadRepository imMessageReadRepository;
    private final EvidenceExportRepository evidenceExportRepository;
    private final AuditService auditService;
    private final UserRepository userRepository;

    public WorkOrderService(WorkOrderRepository workOrderRepository, WorkOrderAssignmentRepository assignmentRepository,
        WorkOrderProcessLogRepository processLogRepository, WorkOrderEvaluationRepository evaluationRepository,
        WorkOrderAppealRepository appealRepository, SupervisionTaskRepository supervisionTaskRepository,
        AlertEventRepository alertEventRepository, ImService imService, WsNotifier wsNotifier,
        WorkOrderAttachmentService workOrderAttachmentService, WorkOrderEvalTagRepository workOrderEvalTagRepository,
        WorkOrderEvalTagRelRepository workOrderEvalTagRelRepository, WorkOrderAttachmentRepository workOrderAttachmentRepository,
        ImSessionRepository imSessionRepository, ImMessageRepository imMessageRepository, ImMessageReadRepository imMessageReadRepository,
        EvidenceExportRepository evidenceExportRepository, AuditService auditService, UserRepository userRepository) {
        this.workOrderRepository = workOrderRepository;
        this.assignmentRepository = assignmentRepository;
        this.processLogRepository = processLogRepository;
        this.evaluationRepository = evaluationRepository;
        this.appealRepository = appealRepository;
        this.supervisionTaskRepository = supervisionTaskRepository;
        this.alertEventRepository = alertEventRepository;
        this.imService = imService;
        this.wsNotifier = wsNotifier;
        this.workOrderAttachmentService = workOrderAttachmentService;
        this.workOrderEvalTagRepository = workOrderEvalTagRepository;
        this.workOrderEvalTagRelRepository = workOrderEvalTagRelRepository;
        this.workOrderAttachmentRepository = workOrderAttachmentRepository;
        this.imSessionRepository = imSessionRepository;
        this.imMessageRepository = imMessageRepository;
        this.imMessageReadRepository = imMessageReadRepository;
        this.evidenceExportRepository = evidenceExportRepository;
        this.auditService = auditService;
        this.userRepository = userRepository;
    }

    @Transactional
    public WorkOrderEntity create(WorkOrderCreateRequest req) {
        WorkOrderEntity entity = new WorkOrderEntity();
        entity.setCode(generateWorkOrderCode());
        entity.setOwnerId(req.getOwnerId());
        entity.setHouseId(req.getHouseId());
        entity.setCategory(req.getCategory());
        entity.setContentText(req.getContentText());
        entity.setLocationText(req.getLocationText());
        entity.setStatus(WorkOrderStatus.PENDING);
        WorkOrderEntity saved = workOrderRepository.save(entity);
        workOrderAttachmentService.bindToWorkOrder(saved.getId(), req.getOwnerId(), req.getAttachmentIds());

        WorkOrderProcessLogEntity initialLog = new WorkOrderProcessLogEntity();
        initialLog.setWorkOrderId(saved.getId());
        initialLog.setOperatorId(req.getOwnerId());
        initialLog.setActionType(ProcessActionType.ACCEPT);
        initialLog.setContentText(buildStartContent(saved));
        initialLog.setMediaUrls(req.getImageUrls() == null ? "" : String.join(",", req.getImageUrls()));
        processLogRepository.save(initialLog);

        imService.getOrCreateByWorkOrder(saved.getId());
        auditWorkOrder("CREATE", saved.getId(), req.getOwnerId(), "{\"impactCount\":1}");
        return saved;
    }

    public WorkOrderEntity get(Long id) {
        return workOrderRepository.findById(id)
            .orElseThrow(() -> new BizException("WORK_ORDER_NOT_FOUND", "work order not found"));
    }

    @Transactional
    public void delete(Long id, Long operatorId) {
        if (operatorId == null || operatorId <= 0) {
            throw new BizException("INVALID_OPERATOR", "operatorId is required");
        }
        WorkOrderEntity entity = get(id);
        if (entity.getStatus() != WorkOrderStatus.PENDING) {
            throw new BizException("INVALID_STATUS", "only PENDING can be deleted");
        }

        evaluationRepository.findByWorkOrderId(id).ifPresent(evaluation -> {
            workOrderEvalTagRelRepository.deleteByEvaluationId(evaluation.getId());
            evaluationRepository.delete(evaluation);
        });
        appealRepository.deleteByWorkOrderId(id);
        processLogRepository.deleteByWorkOrderId(id);
        assignmentRepository.deleteByWorkOrderId(id);
        workOrderAttachmentRepository.deleteByWorkOrderId(id);
        supervisionTaskRepository.deleteBySourceWorkOrderId(id);
        alertEventRepository.deleteByWorkOrderId(id);
        evidenceExportRepository.deleteByWorkOrderId(id);

        imSessionRepository.findByWorkOrderId(id).ifPresent(session -> {
            imMessageReadRepository.deleteBySessionId(session.getId());
            imMessageRepository.deleteBySessionId(session.getId());
            imSessionRepository.delete(session);
        });

        workOrderRepository.delete(entity);
        auditWorkOrder("DELETE", id, operatorId, "{\"impactCount\":1}");
    }

    public PagedResponse<Map<String, Object>> list(Long ownerId, String status, String category, Long assigneeId, Long houseId,
        int page, int size, String sort) {
        Specification<WorkOrderEntity> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (ownerId != null) {
                predicates.add(cb.equal(root.get("ownerId"), ownerId));
            }
            if (assigneeId != null) {
                predicates.add(cb.equal(root.get("acceptedBy"), assigneeId));
            }
            if (houseId != null) {
                predicates.add(cb.equal(root.get("houseId"), houseId));
            }
            if (!isBlank(status)) {
                predicates.add(cb.equal(root.get("status"), parseStatus(status)));
            }
            if (!isBlank(category)) {
                predicates.add(cb.equal(root.get("category"), parseCategory(category)));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };

        Sort pageableSort = parseSort(sort);
        Page<WorkOrderEntity> result = workOrderRepository.findAll(specification, PageRequest.of(page, size, pageableSort));
        List<Map<String, Object>> content = result.getContent().stream().map(this::toWorkOrderRow).toList();
        return PagedResponse.of(content, page, size, result.getTotalElements());
    }

    public Map<String, Object> detail(Long id) {
        WorkOrderEntity workOrder = get(id);
        Map<String, Object> response = new LinkedHashMap<>(toWorkOrderRow(workOrder));
        response.put("completedAt", workOrder.getCompletedAt());
        response.put("closedAt", workOrder.getClosedAt());
        response.put("completedBy", workOrder.getCompletedBy());
        response.put("createdAt", workOrder.getCreatedAt());
        response.put("updatedAt", workOrder.getUpdatedAt());
        return response;
    }

    public Map<String, Object> dashboardSummary() {
        Map<String, Object> payload = new HashMap<>();
        long pendingCount = workOrderRepository.count((root, query, cb) -> cb.equal(root.get("status"), WorkOrderStatus.PENDING));
        long assignedCount = workOrderRepository.count((root, query, cb) -> cb.equal(root.get("status"), WorkOrderStatus.ASSIGNED));
        long inProgressCount =
            workOrderRepository.count((root, query, cb) -> cb.equal(root.get("status"), WorkOrderStatus.IN_PROGRESS));
        long completedCount =
            workOrderRepository.count((root, query, cb) -> cb.equal(root.get("status"), WorkOrderStatus.COMPLETED));
        long closedCount = workOrderRepository.count((root, query, cb) -> cb.equal(root.get("status"), WorkOrderStatus.CLOSED));

        Instant overdueThreshold = Instant.now().minus(2, ChronoUnit.HOURS);
        long overduePending = workOrderRepository.count((root, query, cb) -> cb.and(
            cb.equal(root.get("status"), WorkOrderStatus.PENDING),
            cb.lessThan(root.get("createdAt"), overdueThreshold)));

        payload.put("pending", pendingCount);
        payload.put("assigned", assignedCount);
        payload.put("inProgress", inProgressCount);
        payload.put("completed", completedCount);
        payload.put("closed", closedCount);
        payload.put("overduePending", overduePending);

        // Compatibility for admin-web current summary shape.
        payload.put("pendingCount", pendingCount);
        payload.put("inProgressCount", inProgressCount + assignedCount);
        payload.put("overdueCount", overduePending);
        payload.put("todayClosedCount", closedCount);

        payload.put("supervisionPending", supervisionTaskRepository.findByStatusOrderByDueAtAsc("PENDING").size());
        return payload;
    }

    public Map<String, Object> dashboardKanban(Boolean overdueOnly, String category, Instant from, Instant to, Long houseId,
        Integer minStar, Integer maxStar) {
        WorkOrderCategory categoryEnum = isBlank(category) ? null : parseCategory(category);
        Instant overdueThreshold = Instant.now().minus(2, ChronoUnit.HOURS);
        List<WorkOrderEntity> rows = workOrderRepository.findAll((root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (categoryEnum != null) {
                predicates.add(cb.equal(root.get("category"), categoryEnum));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }
            if (houseId != null) {
                predicates.add(cb.equal(root.get("houseId"), houseId));
            }
            if (Boolean.TRUE.equals(overdueOnly)) {
                predicates.add(cb.equal(root.get("status"), WorkOrderStatus.PENDING));
                predicates.add(cb.lessThan(root.get("createdAt"), overdueThreshold));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        }, Sort.by(Sort.Direction.DESC, "createdAt"));

        if (minStar != null || maxStar != null) {
            rows = rows.stream().filter(workOrder -> {
                var evaluation = evaluationRepository.findByWorkOrderId(workOrder.getId()).orElse(null);
                if (evaluation == null || evaluation.getStar() == null) {
                    return false;
                }
                int star = evaluation.getStar();
                if (minStar != null && star < minStar) {
                    return false;
                }
                if (maxStar != null && star > maxStar) {
                    return false;
                }
                return true;
            }).toList();
        }

        List<Map<String, Object>> pending = new ArrayList<>();
        List<Map<String, Object>> inProgress = new ArrayList<>();
        List<Map<String, Object>> resolved = new ArrayList<>();
        Map<String, List<Map<String, Object>>> columns = new HashMap<>();
        columns.put("PENDING", new ArrayList<>());
        columns.put("ASSIGNED", new ArrayList<>());
        columns.put("IN_PROGRESS", new ArrayList<>());
        columns.put("COMPLETED", new ArrayList<>());
        columns.put("CLOSED", new ArrayList<>());

        for (WorkOrderEntity row : rows) {
            Map<String, Object> item = toKanbanItem(row);
            columns.computeIfAbsent(row.getStatus().name(), key -> new ArrayList<>()).add(item);
            if (row.getStatus() == WorkOrderStatus.PENDING) {
                pending.add(item);
            }
            if (row.getStatus() == WorkOrderStatus.ASSIGNED || row.getStatus() == WorkOrderStatus.IN_PROGRESS) {
                inProgress.add(item);
            }
            if (row.getStatus() == WorkOrderStatus.COMPLETED || row.getStatus() == WorkOrderStatus.CLOSED) {
                resolved.add(item);
            }
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("columns", columns);
        payload.put("total", rows.size());
        payload.put("pending", pending);
        payload.put("inProgress", inProgress);
        payload.put("resolved", resolved);
        return payload;
    }

    public Map<String, Object> supervision(Long workOrderId) {
        get(workOrderId);
        SupervisionTaskEntity task = supervisionTaskRepository.findFirstBySourceWorkOrderIdOrderByCreatedAtDesc(workOrderId)
            .orElse(null);
        if (task == null) {
            return Map.of("workOrderId", workOrderId, "exists", false);
        }
        return Map.of("workOrderId", workOrderId, "exists", true, "task", task);
    }

    @Transactional
    public SupervisionTaskEntity saveSupervisionResult(Long workOrderId, Long operatorId, String resultText, String status) {
        get(workOrderId);
        SupervisionTaskEntity task = supervisionTaskRepository.findFirstBySourceWorkOrderIdOrderByCreatedAtDesc(workOrderId)
            .orElseGet(() -> {
                SupervisionTaskEntity created = new SupervisionTaskEntity();
                created.setSourceWorkOrderId(workOrderId);
                created.setTriggerType("MANUAL");
                created.setStatus("PENDING");
                created.setDueAt(Instant.now().plus(24, ChronoUnit.HOURS));
                created.setAssigneeId(operatorId);
                return supervisionTaskRepository.save(created);
            });

        task.setResultText(resultText);
        task.setAssigneeId(operatorId);
        task.setStatus(isBlank(status) ? "RESOLVED" : status.trim().toUpperCase());
        return supervisionTaskRepository.save(task);
    }

    @Transactional
    public WorkOrderEntity claim(Long workOrderId, Long staffId) {
        WorkOrderEntity entity = get(workOrderId);
        if (entity.getStatus() != WorkOrderStatus.PENDING) {
            throw new BizException("INVALID_STATUS", "only PENDING can be claimed");
        }
        entity.setStatus(WorkOrderStatus.IN_PROGRESS);
        entity.setAcceptedBy(staffId);
        workOrderRepository.save(entity);

        WorkOrderAssignmentEntity assign = new WorkOrderAssignmentEntity();
        assign.setWorkOrderId(workOrderId);
        assign.setActionType(AssignmentActionType.CLAIM);
        assign.setToUserId(staffId);
        assign.setActionAt(Instant.now());
        assignmentRepository.save(assign);
        auditWorkOrder("CLAIM", workOrderId, staffId, "{\"impactCount\":1}");
        return entity;
    }

    @Transactional
    public WorkOrderEntity assign(Long workOrderId, AssignRequest req) {
        WorkOrderEntity entity = get(workOrderId);
        if (entity.getStatus() != WorkOrderStatus.PENDING) {
            throw new BizException("INVALID_STATUS", "only PENDING can be assigned");
        }
        entity.setStatus(WorkOrderStatus.IN_PROGRESS);
        entity.setAcceptedBy(req.getStaffId());
        entity.setAssignedBy(req.getAdminId());
        workOrderRepository.save(entity);

        WorkOrderAssignmentEntity assign = new WorkOrderAssignmentEntity();
        assign.setWorkOrderId(workOrderId);
        assign.setActionType(AssignmentActionType.ASSIGN);
        assign.setFromUserId(req.getAdminId());
        assign.setToUserId(req.getStaffId());
        assign.setActionAt(Instant.now());
        assign.setRemark(req.getRemark());
        assignmentRepository.save(assign);

        WorkOrderProcessLogEntity assignLog = new WorkOrderProcessLogEntity();
        assignLog.setWorkOrderId(workOrderId);
        assignLog.setOperatorId(req.getAdminId());
        assignLog.setActionType(ProcessActionType.PROCESS);
        assignLog.setContentText(buildAssignContent(req.getStaffId(), req.getRemark()));
        assignLog.setMediaUrls("");
        processLogRepository.save(assignLog);

        auditWorkOrder("ASSIGN", workOrderId, req.getAdminId(), "{\"impactCount\":1}");
        return entity;
    }

    @Transactional
    public List<WorkOrderEntity> batchAssign(List<Long> workOrderIds, AssignRequest req) {
        if (workOrderIds == null || workOrderIds.isEmpty()) {
            throw new BizException("WORK_ORDER_BATCH_ASSIGN_EMPTY", "请先选择需要批量指派的工单");
        }
        List<WorkOrderEntity> result = new ArrayList<>();
        for (Long workOrderId : workOrderIds.stream().distinct().toList()) {
            result.add(assign(workOrderId, req));
        }
        auditWorkOrder("BATCH_ASSIGN", null, req.getAdminId(), "{\"impactCount\":" + result.size() + "}");
        return result;
    }

    @Transactional
    public WorkOrderProcessLogEntity addProcessLog(Long workOrderId, ProcessLogCreateRequest req) {
        WorkOrderEntity entity = get(workOrderId);
        if (entity.getStatus() == WorkOrderStatus.CLOSED || entity.getStatus() == WorkOrderStatus.COMPLETED) {
            throw new BizException("INVALID_STATUS", "closed/completed work order cannot add process log");
        }
        if (entity.getStatus() == WorkOrderStatus.ASSIGNED) {
            entity.setStatus(WorkOrderStatus.IN_PROGRESS);
            workOrderRepository.save(entity);
        }

        WorkOrderProcessLogEntity logEntity = new WorkOrderProcessLogEntity();
        logEntity.setWorkOrderId(workOrderId);
        logEntity.setOperatorId(req.getOperatorId());
        logEntity.setActionType(ProcessActionType.PROCESS);
        logEntity.setContentText(req.getContentText());
        logEntity.setMediaUrls(req.getMediaUrls() == null ? "" : String.join(",", req.getMediaUrls()));
        List<Long> attachmentIds = extractAttachmentIds(logEntity.getMediaUrls());
        if (!attachmentIds.isEmpty()) {
            workOrderAttachmentService.bindToWorkOrder(workOrderId, null, attachmentIds);
        }
        WorkOrderProcessLogEntity saved = processLogRepository.save(logEntity);

        wsNotifier.push("/topic/workorder.timeline.updated",
            Map.of("workOrderId", workOrderId, "processLogId", saved.getId()));
        auditWorkOrder("PROCESS", workOrderId, req.getOperatorId(), "{\"impactCount\":1}");
        return saved;
    }

    @Transactional
    public WorkOrderEntity complete(Long workOrderId, Long operatorId) {
        WorkOrderEntity entity = get(workOrderId);
        if (entity.getStatus() != WorkOrderStatus.IN_PROGRESS && entity.getStatus() != WorkOrderStatus.ASSIGNED) {
            throw new BizException("INVALID_STATUS", "only ASSIGNED/IN_PROGRESS can complete");
        }
        entity.setStatus(WorkOrderStatus.COMPLETED);
        entity.setCompletedAt(Instant.now());
        entity.setCompletedBy(operatorId);
        workOrderRepository.save(entity);

        WorkOrderProcessLogEntity logEntity = new WorkOrderProcessLogEntity();
        logEntity.setWorkOrderId(workOrderId);
        logEntity.setOperatorId(operatorId);
        logEntity.setActionType(ProcessActionType.COMPLETE);
        logEntity.setContentText("\u5de5\u5355\u5df2\u5b8c\u6210");
        logEntity.setMediaUrls("");
        processLogRepository.save(logEntity);
        imService.markReadOnlyByWorkOrder(workOrderId);
        auditWorkOrder("COMPLETE", workOrderId, operatorId, "{\"impactCount\":1}");
        return entity;
    }

    @Transactional
    public WorkOrderEvaluationEntity evaluate(Long workOrderId, Long ownerId, Integer star, String comment) {
        return evaluate(workOrderId, ownerId, star, comment, Collections.emptyList());
    }

    @Transactional
    public WorkOrderEvaluationEntity evaluate(Long workOrderId, Long ownerId, Integer star, String comment, List<Long> tagIds) {
        WorkOrderEntity entity = get(workOrderId);
        validateEvaluationRequest(entity, ownerId, star, comment, tagIds, false);
        if (evaluationRepository.findByWorkOrderId(workOrderId).isPresent()) {
            throw new BizException("DUPLICATED_EVALUATION", "already evaluated");
        }

        WorkOrderEvaluationEntity eval = new WorkOrderEvaluationEntity();
        eval.setWorkOrderId(workOrderId);
        eval.setOwnerId(ownerId);
        eval.setStaffId(resolveRatingStaffId(entity));
        eval.setStar(star);
        eval.setCommentText(trimToNull(comment));
        eval = evaluationRepository.save(eval);

        saveEvaluationTags(eval.getId(), tagIds);

        if (star == 1) {
            SupervisionTaskEntity task = new SupervisionTaskEntity();
            task.setSourceWorkOrderId(workOrderId);
            task.setTriggerType("LOW_SCORE");
            task.setStatus("PENDING");
            task.setDueAt(Instant.now().plus(24, ChronoUnit.HOURS));
            supervisionTaskRepository.save(task);
        }
        auditWorkOrder("EVALUATE", workOrderId, ownerId, "{\"impactCount\":1}");
        return eval;
    }

    @Transactional
    public WorkOrderEvaluationEntity updateEvaluation(Long workOrderId, Long ownerId, Integer star, String comment,
        List<Long> tagIds) {
        WorkOrderEntity entity = get(workOrderId);
        validateEvaluationRequest(entity, ownerId, star, comment, tagIds, true);

        WorkOrderEvaluationEntity evaluation = evaluationRepository.findByWorkOrderId(workOrderId)
            .orElseThrow(() -> new BizException("WORK_ORDER_EVALUATION_NOT_FOUND", "evaluation not found"));
        if (!ownerId.equals(evaluation.getOwnerId())) {
            throw new BizException("WORK_ORDER_EVALUATION_FORBIDDEN", "owner has no permission to edit evaluation");
        }
        if (evaluation.getEditCount() != null && evaluation.getEditCount() >= 1) {
            throw new BizException("WORK_ORDER_EVALUATION_EDIT_LIMIT", "evaluation can only be edited once");
        }

        Instant deadline = evaluation.getCreatedAt().plus(EVALUATION_EDIT_WINDOW);
        if (Instant.now().isAfter(deadline)) {
            throw new BizException("WORK_ORDER_EVALUATION_EDIT_EXPIRED", "evaluation edit window expired");
        }

        evaluation.setStar(star);
        evaluation.setCommentText(trimToNull(comment));
        evaluation.setEdited(true);
        evaluation.setEditedAt(Instant.now());
        evaluation.setEditCount((evaluation.getEditCount() == null ? 0 : evaluation.getEditCount()) + 1);
        evaluation = evaluationRepository.save(evaluation);

        workOrderEvalTagRelRepository.deleteByEvaluationId(evaluation.getId());
        saveEvaluationTags(evaluation.getId(), tagIds);
        auditWorkOrder("EDIT_EVALUATION", workOrderId, ownerId, "{\"impactCount\":1}");
        return evaluation;
    }

    private void auditWorkOrder(String action, Long workOrderId, Long actorId, String extraJson) {
        AuditWriteRequest audit = new AuditWriteRequest();
        audit.setModule("WORK_ORDER");
        audit.setEventType(action);
        audit.setAction(action);
        audit.setActorId(actorId);
        audit.setTargetType("WORK_ORDER");
        audit.setTargetId(workOrderId);
        audit.setTargetName(workOrderId == null ? "BATCH" : "WO-" + workOrderId);
        audit.setExtraJson(extraJson);
        auditService.record(audit);
    }

    public WorkOrderEvaluationDetailResponse getEvaluation(Long workOrderId, Long ownerId) {
        WorkOrderEntity entity = get(workOrderId);
        WorkOrderEvaluationEntity evaluation = evaluationRepository.findByWorkOrderId(workOrderId)
            .orElseThrow(() -> new BizException("WORK_ORDER_EVALUATION_NOT_FOUND", "evaluation not found"));

        if (ownerId != null && ownerId > 0 && !ownerId.equals(entity.getOwnerId())) {
            throw new BizException("WORK_ORDER_EVALUATION_FORBIDDEN", "owner has no permission to view evaluation");
        }

        return toEvaluationDetail(evaluation);
    }

    public Map<String, Object> buildEvaluationSummary(Long workOrderId) {
        return evaluationRepository.findByWorkOrderId(workOrderId)
            .map(evaluation -> {
                WorkOrderEvaluationDetailResponse detail = toEvaluationDetail(evaluation);
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("star", detail.getStar());
                map.put("tagNames", detail.getTags().stream().map(WorkOrderEvalTagResponse::getTagName).toList());
                map.put("commentText", detail.getCommentText());
                map.put("evaluatedAt", detail.getCreatedAt());
                map.put("isEdited", detail.isEdited());
                return map;
            })
            .orElse(null);
    }

    @Transactional
    public WorkOrderAppealEntity appeal(Long workOrderId, Long ownerId, String reason) {
        WorkOrderAppealEntity appeal = new WorkOrderAppealEntity();
        appeal.setWorkOrderId(workOrderId);
        appeal.setOwnerId(ownerId);
        appeal.setReason(reason);
        appeal.setStatus(AppealStatus.PENDING);
        return appealRepository.save(appeal);
    }

    public List<Map<String, Object>> timeline(Long workOrderId) {
        WorkOrderEntity workOrder = get(workOrderId);
        List<WorkOrderProcessLogEntity> logs = new ArrayList<>(
            processLogRepository.findByWorkOrderIdOrderByCreatedAtAsc(workOrderId));
        String startContent = buildStartContent(workOrder);

        boolean hasStartEntry = false;
        for (WorkOrderProcessLogEntity log : logs) {
            if (log.getActionType() == ProcessActionType.ACCEPT) {
                hasStartEntry = true;
                if (isBlank(log.getContentText()) || looksLikeMojibake(log.getContentText())) {
                    log.setContentText(startContent);
                }
            }
        }

        if (!hasStartEntry) {
            WorkOrderProcessLogEntity initial = new WorkOrderProcessLogEntity();
            initial.setWorkOrderId(workOrderId);
            initial.setOperatorId(workOrder.getOwnerId() == null ? 0L : workOrder.getOwnerId());
            initial.setActionType(ProcessActionType.ACCEPT);
            initial.setContentText(startContent);
            initial.setMediaUrls("");
            initial.setCreatedAt(workOrder.getCreatedAt());
            initial.setUpdatedAt(workOrder.getCreatedAt());
            logs.add(0, initial);
        }

        return logs.stream().map(item -> {
            Map<String, Object> row = new LinkedHashMap<>();
            Long operatorId = resolveTimelineOperatorId(workOrder, item);
            String operatorName = resolveUserDisplayName(operatorId);
            row.put("id", item.getId());
            row.put("workOrderId", item.getWorkOrderId());
            row.put("operatorId", operatorId);
            row.put("operatorName", operatorName);
            row.put("actionType", item.getActionType() == null ? null : item.getActionType().name());
            row.put("contentText", item.getContentText());
            row.put("mediaUrls", item.getMediaUrls());
            row.put("createdAt", item.getCreatedAt());
            row.put("updatedAt", item.getUpdatedAt());
            return row;
        }).toList();
    }

    private Long resolveTimelineOperatorId(WorkOrderEntity workOrder, WorkOrderProcessLogEntity logEntity) {
        Long operatorId = logEntity.getOperatorId();
        if (operatorId != null && operatorId > 0) {
            return operatorId;
        }

        ProcessActionType actionType = logEntity.getActionType();
        if (actionType == ProcessActionType.ACCEPT && workOrder.getOwnerId() != null && workOrder.getOwnerId() > 0) {
            return workOrder.getOwnerId();
        }
        if ((actionType == ProcessActionType.PROCESS || actionType == ProcessActionType.COMPLETE)
            && workOrder.getAcceptedBy() != null && workOrder.getAcceptedBy() > 0) {
            return workOrder.getAcceptedBy();
        }
        if (actionType == ProcessActionType.COMPLETE
            && workOrder.getCompletedBy() != null && workOrder.getCompletedBy() > 0) {
            return workOrder.getCompletedBy();
        }
        if (workOrder.getAcceptedBy() != null && workOrder.getAcceptedBy() > 0) {
            return workOrder.getAcceptedBy();
        }
        return null;
    }

    private String resolveUserDisplayName(Long userId) {
        String displayName = resolveUserDisplayNameNullable(userId);
        return displayName == null ? "-" : displayName;
    }

    private String resolveUserMobileNullable(Long userId) {
        if (userId == null || userId <= 0) {
            return null;
        }
        return userRepository.findById(userId)
            .map(user -> trimToNull(user.getMobile()))
            .orElse(null);
    }

    private String resolveUserDisplayNameNullable(Long userId) {
        if (userId == null || userId <= 0) {
            return null;
        }
        return userRepository.findById(userId).map(user -> {
            String name = trimToNull(user.getName());
            if (name != null) {
                return name;
            }
            String mobile = trimToNull(user.getMobile());
            if (mobile != null) {
                return mobile;
            }
            return null;
        }).orElse(null);
    }

    private Map<String, Object> toWorkOrderRow(WorkOrderEntity workOrder) {
        Map<String, Object> row = new LinkedHashMap<>();
        Long acceptedBy = workOrder.getAcceptedBy();
        String acceptedByName = resolveUserDisplayNameNullable(acceptedBy);
        String acceptedByMobile = resolveUserMobileNullable(acceptedBy);
        row.put("id", workOrder.getId());
        row.put("code", workOrder.getCode());
        row.put("ownerId", workOrder.getOwnerId());
        row.put("houseId", workOrder.getHouseId());
        row.put("category", workOrder.getCategory());
        row.put("contentText", workOrder.getContentText());
        row.put("locationText", workOrder.getLocationText());
        row.put("status", workOrder.getStatus());
        row.put("acceptedBy", acceptedBy);
        row.put("acceptedByName", acceptedByName);
        row.put("acceptedByMobile", acceptedByMobile);
        row.put("processorId", acceptedBy);
        row.put("processorName", acceptedByName);
        row.put("processorMobile", acceptedByMobile);
        row.put("assignedBy", workOrder.getAssignedBy());
        WorkOrderStatus status = workOrder.getStatus();
        if (status == WorkOrderStatus.COMPLETED || status == WorkOrderStatus.CLOSED) {
            row.put("evaluationSummary", buildEvaluationSummary(workOrder.getId()));
        } else {
            row.put("evaluationSummary", null);
        }
        row.put("createdAt", workOrder.getCreatedAt());
        row.put("updatedAt", workOrder.getUpdatedAt());
        return row;
    }

    private Map<String, Object> toKanbanItem(WorkOrderEntity workOrder) {
        Map<String, Object> row = new LinkedHashMap<>(toWorkOrderRow(workOrder));
        row.put("completedAt", workOrder.getCompletedAt());
        row.put("closedAt", workOrder.getClosedAt());
        row.put("completedBy", workOrder.getCompletedBy());
        row.put("createdAt", workOrder.getCreatedAt());
        row.put("updatedAt", workOrder.getUpdatedAt());
        return row;
    }

    private String buildAssignContent(Long staffId, String remark) {
        String assigneeName = resolveUserDisplayName(staffId);
        StringBuilder builder = new StringBuilder("工单已指派给：")
            .append(assigneeName);
        if (staffId != null && staffId > 0) {
            builder.append("（ID:").append(staffId).append("）");
        }
        String normalizedRemark = trimToNull(remark);
        if (normalizedRemark != null) {
            builder.append("；备注：").append(normalizedRemark);
        }
        return builder.toString();
    }

    @Transactional
    @Scheduled(cron = "0 0 2 * * ?")
    public void autoCloseCompletedJob() {
        Instant threshold = Instant.now().minus(7, ChronoUnit.DAYS);
        List<WorkOrderEntity> toClose = workOrderRepository.findByStatusAndCompletedAtBefore(WorkOrderStatus.COMPLETED,
            threshold);
        for (WorkOrderEntity workOrder : toClose) {
            boolean evaluated = evaluationRepository.findByWorkOrderId(workOrder.getId()).isPresent();
            boolean appealed = appealRepository.existsByWorkOrderId(workOrder.getId());
            if (!evaluated && !appealed) {
                workOrder.setStatus(WorkOrderStatus.CLOSED);
                workOrder.setClosedAt(Instant.now());
                workOrderRepository.save(workOrder);
                imService.markReadOnlyByWorkOrder(workOrder.getId());
            }
        }
    }

    @Transactional
    @Scheduled(cron = "0 */5 * * * ?")
    public void timeoutAlertJob() {
        Instant threshold = Instant.now().minus(2, ChronoUnit.HOURS);
        List<WorkOrderEntity> timeout = workOrderRepository.findByStatusAndCreatedAtBefore(WorkOrderStatus.PENDING,
            threshold);
        for (WorkOrderEntity workOrder : timeout) {
            AlertEventEntity event = new AlertEventEntity();
            event.setWorkOrderId(workOrder.getId());
            event.setAlertType("TIMEOUT");
            event.setThresholdMinutes(120);
            event.setTriggeredAt(Instant.now());
            event.setStatus("NEW");
            alertEventRepository.save(event);
            wsNotifier.push("/topic/workorder.timeout.alert", Map.of("workOrderId", workOrder.getId()));
        }
        if (!timeout.isEmpty()) {
            log.info("timeout alerts generated count={}", timeout.size());
        }
    }

    private void validateEvaluationRequest(WorkOrderEntity entity, Long ownerId, Integer star, String comment,
        List<Long> tagIds, boolean forEdit) {
        if (!ownerId.equals(entity.getOwnerId())) {
            throw new BizException("WORK_ORDER_EVALUATION_FORBIDDEN", "owner has no permission to evaluate this work order");
        }
        if (entity.getStatus() != WorkOrderStatus.COMPLETED) {
            throw new BizException("INVALID_STATUS", "only COMPLETED can be evaluated");
        }
        if (star == null || star < 1 || star > 5) {
            throw new BizException("WORK_ORDER_EVALUATION_STAR_INVALID", "star must be between 1 and 5");
        }
        boolean noComment = isBlank(comment);
        boolean noTags = tagIds == null || tagIds.isEmpty();
        if (noComment && noTags) {
            throw new BizException("WORK_ORDER_EVALUATION_EMPTY", "comment or tagIds is required");
        }
        if (!forEdit && evaluationRepository.findByWorkOrderId(entity.getId()).isPresent()) {
            throw new BizException("DUPLICATED_EVALUATION", "already evaluated");
        }
    }

    private Long resolveRatingStaffId(WorkOrderEntity entity) {
        if (entity.getCompletedBy() != null && entity.getCompletedBy() > 0) {
            return entity.getCompletedBy();
        }
        if (entity.getAcceptedBy() != null && entity.getAcceptedBy() > 0) {
            return entity.getAcceptedBy();
        }
        return null;
    }

    private void saveEvaluationTags(Long evaluationId, List<Long> tagIds) {
        if (tagIds == null || tagIds.isEmpty()) {
            return;
        }
        List<Long> uniqueIds = tagIds.stream().filter(id -> id != null && id > 0).distinct().toList();
        if (uniqueIds.isEmpty()) {
            return;
        }
        List<WorkOrderEvalTagEntity> tags = workOrderEvalTagRepository.findAllById(uniqueIds);
        Set<Long> enabledIds = tags.stream().filter(WorkOrderEvalTagEntity::isEnabled).map(WorkOrderEvalTagEntity::getId)
            .collect(Collectors.toSet());
        if (enabledIds.size() != uniqueIds.size()) {
            throw new BizException("WORK_ORDER_EVALUATION_TAG_INVALID", "tagIds contains invalid or disabled tag");
        }
        List<WorkOrderEvalTagRelEntity> relList = new ArrayList<>();
        for (Long tagId : uniqueIds) {
            WorkOrderEvalTagRelEntity rel = new WorkOrderEvalTagRelEntity();
            rel.setEvaluationId(evaluationId);
            rel.setTagId(tagId);
            relList.add(rel);
        }
        workOrderEvalTagRelRepository.saveAll(relList);
    }

    private WorkOrderEvaluationDetailResponse toEvaluationDetail(WorkOrderEvaluationEntity evaluation) {
        WorkOrderEvaluationDetailResponse response = new WorkOrderEvaluationDetailResponse();
        response.setEvaluationId(evaluation.getId());
        response.setWorkOrderId(evaluation.getWorkOrderId());
        response.setOwnerId(evaluation.getOwnerId());
        response.setStaffId(evaluation.getStaffId());
        response.setStar(evaluation.getStar());
        response.setCommentText(evaluation.getCommentText());
        response.setCreatedAt(evaluation.getCreatedAt());
        response.setEdited(evaluation.isEdited());
        response.setEditedAt(evaluation.getEditedAt());
        response.setEditCount(evaluation.getEditCount());

        List<WorkOrderEvalTagRelEntity> relList = workOrderEvalTagRelRepository.findByEvaluationId(evaluation.getId());
        List<Long> tagIds = relList.stream().map(WorkOrderEvalTagRelEntity::getTagId).toList();
        Map<Long, WorkOrderEvalTagEntity> tagMap = workOrderEvalTagRepository.findAllById(tagIds).stream()
            .collect(Collectors.toMap(WorkOrderEvalTagEntity::getId, t -> t));
        List<WorkOrderEvalTagResponse> tags = relList.stream().map(rel -> tagMap.get(rel.getTagId())).filter(t -> t != null)
            .sorted((a, b) -> Integer.compare(a.getSortNo(), b.getSortNo()))
            .map(this::toTagResponse)
            .toList();
        response.setTags(tags);

        Instant deadline = evaluation.getCreatedAt().plus(EVALUATION_EDIT_WINDOW);
        long secondsLeft = Duration.between(Instant.now(), deadline).toSeconds();
        boolean canEdit = (evaluation.getEditCount() == null || evaluation.getEditCount() < 1) && secondsLeft > 0;
        response.setCanEdit(canEdit);
        response.setEditableSecondsLeft(Math.max(secondsLeft, 0));
        return response;
    }

    private WorkOrderEvalTagResponse toTagResponse(WorkOrderEvalTagEntity entity) {
        WorkOrderEvalTagResponse response = new WorkOrderEvalTagResponse();
        response.setId(entity.getId());
        response.setTagCode(entity.getTagCode());
        response.setTagName(entity.getTagName());
        response.setSentiment(entity.getSentiment());
        response.setEnabled(entity.isEnabled());
        response.setSortNo(entity.getSortNo());
        return response;
    }

    private WorkOrderStatus parseStatus(String value) {
        try {
            return WorkOrderStatus.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BizException("INVALID_WORK_ORDER_STATUS", "unknown work order status");
        }
    }

    private WorkOrderCategory parseCategory(String value) {
        try {
            return WorkOrderCategory.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BizException("INVALID_WORK_ORDER_CATEGORY", "unknown work order category");
        }
    }

    private Sort parseSort(String sort) {
        if (isBlank(sort)) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        String normalized = sort.trim();
        if ("createdAt,asc".equalsIgnoreCase(normalized)) {
            return Sort.by(Sort.Direction.ASC, "createdAt");
        }
        if ("updatedAt,asc".equalsIgnoreCase(normalized)) {
            return Sort.by(Sort.Direction.ASC, "updatedAt");
        }
        if ("updatedAt,desc".equalsIgnoreCase(normalized)) {
            return Sort.by(Sort.Direction.DESC, "updatedAt");
        }
        return Sort.by(Sort.Direction.DESC, "createdAt");
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String buildStartContent(WorkOrderEntity workOrder) {
        String content = trimToNull(workOrder.getContentText());
        if (content == null) {
            return "\u4e1a\u4e3b\u53d1\u8d77\u5de5\u5355";
        }
        return "\u4e1a\u4e3b\u53d1\u8d77\u5de5\u5355\uff1a" + content;
    }

    private static boolean looksLikeMojibake(String text) {
        return false;
    }

    private String generateWorkOrderCode() {
        String base = "WO" + WORK_ORDER_CODE_FORMATTER.format(Instant.now());
        String code = base;
        int index = 1;
        while (workOrderRepository.findByCode(code).isPresent()) {
            code = base + String.format("%02d", index++);
        }
        return code;
    }

    private List<Long> extractAttachmentIds(String content) {
        if (isBlank(content)) {
            return List.of();
        }
        Matcher matcher = ATTACHMENT_ID_PATTERN.matcher(content);
        List<Long> ids = new ArrayList<>();
        while (matcher.find()) {
            try {
                ids.add(Long.parseLong(matcher.group(1)));
            } catch (NumberFormatException ignored) {
                // Ignore invalid id.
            }
        }
        return ids.stream().distinct().toList();
    }
}

