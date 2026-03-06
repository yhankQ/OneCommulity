package com.onecommunity.property.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.controller.dto.ProcessLogCreateRequest;
import com.onecommunity.property.controller.dto.WorkOrderCreateRequest;
import com.onecommunity.property.domain.entity.OwnerFeedbackEntity;
import com.onecommunity.property.domain.entity.OwnerFeedbackProcessConfigEntity;
import com.onecommunity.property.domain.entity.OwnerFeedbackProgressEntity;
import com.onecommunity.property.domain.entity.OwnerFeedbackReplyTemplateEntity;
import com.onecommunity.property.domain.entity.OwnerFeedbackTypeConfigEntity;
import com.onecommunity.property.domain.entity.UserEntity;
import com.onecommunity.property.domain.model.WorkOrderCategory;
import com.onecommunity.property.repository.OwnerFeedbackProcessConfigRepository;
import com.onecommunity.property.repository.OwnerFeedbackProgressRepository;
import com.onecommunity.property.repository.OwnerFeedbackReplyTemplateRepository;
import com.onecommunity.property.repository.OwnerFeedbackRepository;
import com.onecommunity.property.repository.OwnerFeedbackTypeConfigRepository;
import com.onecommunity.property.repository.UserRepository;
import com.onecommunity.property.repository.WorkOrderRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OwnerFeedbackService {

    private static final List<String> FEEDBACK_TYPES = List.of("COMPLAINT", "SUGGESTION", "REPORT", "PRAISE");
    private static final List<String> URGENCY_TYPES = List.of("NORMAL", "URGENT", "VERY_URGENT");
    private static final List<String> EXPECTED_TIME_TYPES = List.of("IMMEDIATE", "IN_24H", "IN_3D", "IN_7D");
    private static final List<String> STATUS_TYPES = List.of("PENDING", "ACCEPTED", "PROCESSING", "REPLIED", "CLOSED", "REJECTED");
    private static final Pattern WORK_ORDER_CODE_PATTERN = Pattern.compile("\\bWO\\d{14,}\\b", Pattern.CASE_INSENSITIVE);

    private final OwnerFeedbackRepository ownerFeedbackRepository;
    private final OwnerFeedbackProgressRepository ownerFeedbackProgressRepository;
    private final UserRepository userRepository;
    private final ReminderService reminderService;
    private final ObjectMapper objectMapper;
    private final OwnerFeedbackTypeConfigRepository ownerFeedbackTypeConfigRepository;
    private final OwnerFeedbackProcessConfigRepository ownerFeedbackProcessConfigRepository;
    private final OwnerFeedbackReplyTemplateRepository ownerFeedbackReplyTemplateRepository;
    private final WorkOrderService workOrderService;
    private final WorkOrderRepository workOrderRepository;

    public OwnerFeedbackService(
        OwnerFeedbackRepository ownerFeedbackRepository,
        OwnerFeedbackProgressRepository ownerFeedbackProgressRepository,
        UserRepository userRepository,
        ReminderService reminderService,
        ObjectMapper objectMapper,
        OwnerFeedbackTypeConfigRepository ownerFeedbackTypeConfigRepository,
        OwnerFeedbackProcessConfigRepository ownerFeedbackProcessConfigRepository,
        OwnerFeedbackReplyTemplateRepository ownerFeedbackReplyTemplateRepository,
        WorkOrderService workOrderService,
        WorkOrderRepository workOrderRepository
    ) {
        this.ownerFeedbackRepository = ownerFeedbackRepository;
        this.ownerFeedbackProgressRepository = ownerFeedbackProgressRepository;
        this.userRepository = userRepository;
        this.reminderService = reminderService;
        this.objectMapper = objectMapper;
        this.ownerFeedbackTypeConfigRepository = ownerFeedbackTypeConfigRepository;
        this.ownerFeedbackProcessConfigRepository = ownerFeedbackProcessConfigRepository;
        this.ownerFeedbackReplyTemplateRepository = ownerFeedbackReplyTemplateRepository;
        this.workOrderService = workOrderService;
        this.workOrderRepository = workOrderRepository;
    }

    @Transactional
    public Map<String, Object> ownerCreate(
        Long ownerId,
        String typeCode,
        String subTypeCode,
        String title,
        String contentText,
        String locationText,
        Boolean anonymousFlag,
        Boolean confidentialFlag,
        List<String> mediaUrls,
        String expectedTimeCode,
        String urgencyCode
    ) {
        UserEntity owner = requireOwner(ownerId);
        String normalizedType = normalizeType(typeCode, FEEDBACK_TYPES, "投诉类型不合法");
        String normalizedUrgency = normalizeType(urgencyCode, URGENCY_TYPES, "紧急程度不合法", "NORMAL");
        String normalizedExpected = normalizeType(expectedTimeCode, EXPECTED_TIME_TYPES, "期望处理时效不合法", "IN_24H");
        if (title == null || title.isBlank()) {
            throw new BizException("OWNER_FEEDBACK_TITLE_REQUIRED", "标题不能为空");
        }
        if (contentText == null || contentText.isBlank()) {
            throw new BizException("OWNER_FEEDBACK_CONTENT_REQUIRED", "内容不能为空");
        }
        if (mediaUrls != null && mediaUrls.size() > 6) {
            throw new BizException("OWNER_FEEDBACK_MEDIA_TOO_MANY", "最多只能上传6个附件");
        }

        OwnerFeedbackEntity entity = new OwnerFeedbackEntity();
        entity.setFeedbackNo(buildFeedbackNo());
        entity.setOwnerId(ownerId);
        entity.setTypeCode(normalizedType);
        entity.setSubTypeCode(trimToNull(subTypeCode));
        entity.setTitle(title.trim());
        entity.setContentText(contentText.trim());
        entity.setLocationText(trimToNull(locationText));
        entity.setAnonymousFlag(Boolean.TRUE.equals(anonymousFlag));
        entity.setConfidentialFlag(Boolean.TRUE.equals(confidentialFlag));
        entity.setMediaJson(writeJson(mediaUrls == null ? List.of() : mediaUrls));
        entity.setExpectedTimeCode(normalizedExpected);
        entity.setUrgencyCode(normalizedUrgency);
        entity.setStatusCode("PENDING");
        entity.setCreatedAt(Instant.now());
        entity.setUpdatedAt(Instant.now());
        OwnerFeedbackEntity saved = ownerFeedbackRepository.save(entity);

        appendProgress(saved.getId(), "CREATE", ownerId, owner.getName(), "业主提交了投诉建议", mediaUrls);
        reminderService.create(
            ownerId,
            "FEEDBACK_CREATED",
            "閹绘劒姘﹂幋鎰",
            "您的投诉建议已提交，单号：" + saved.getFeedbackNo(),
            "OWNER_FEEDBACK",
            saved.getId()
        );

        return toOwnerSummary(saved, owner);
    }

    public PagedResponse<Map<String, Object>> ownerList(Long ownerId, String status, int page, int size) {
        requireOwner(ownerId);
        String normalizedStatus = status == null || status.isBlank() ? null : normalizeType(status, STATUS_TYPES, "状态值不合法");
        Specification<OwnerFeedbackEntity> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("ownerId"), ownerId));
            if (normalizedStatus != null) {
                predicates.add(cb.equal(root.get("statusCode"), normalizedStatus));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200), Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = ownerFeedbackRepository.findAll(specification, pageable);
        List<Map<String, Object>> content = result.getContent().stream().map(row -> toOwnerSummary(row, null)).toList();
        return new PagedResponse<>(content, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(), result.isFirst(), result.isLast());
    }

    public Map<String, Object> ownerDetail(Long ownerId, Long feedbackId) {
        UserEntity owner = requireOwner(ownerId);
        OwnerFeedbackEntity feedback = ownerFeedbackRepository.findByIdAndOwnerId(feedbackId, ownerId)
            .orElseThrow(() -> new BizException("OWNER_FEEDBACK_NOT_FOUND", "投诉记录不存在"));
        return toDetail(feedback, owner);
    }

    @Transactional
    public Map<String, Object> ownerUrge(Long ownerId, Long feedbackId) {
        UserEntity owner = requireOwner(ownerId);
        OwnerFeedbackEntity feedback = ownerFeedbackRepository.findByIdAndOwnerId(feedbackId, ownerId)
            .orElseThrow(() -> new BizException("OWNER_FEEDBACK_NOT_FOUND", "投诉记录不存在"));
        if (List.of("CLOSED", "REJECTED").contains(feedback.getStatusCode())) {
            throw new BizException("OWNER_FEEDBACK_URGE_FORBIDDEN", "已关闭或已驳回的记录不能催办");
        }
        int maxUrgeCount = ownerFeedbackProcessConfigRepository.findByTypeCode(feedback.getTypeCode())
            .map(OwnerFeedbackProcessConfigEntity::getUrgeMaxCount)
            .orElse(10);
        if ((feedback.getUrgeCount() == null ? 0 : feedback.getUrgeCount()) >= maxUrgeCount) {
            throw new BizException("OWNER_FEEDBACK_URGE_LIMIT", "催办次数已达上限");
        }
        feedback.setUrgeCount((feedback.getUrgeCount() == null ? 0 : feedback.getUrgeCount()) + 1);
        feedback.setLastUrgeAt(Instant.now());
        feedback.setUpdatedAt(Instant.now());
        OwnerFeedbackEntity saved = ownerFeedbackRepository.save(feedback);
        appendProgress(saved.getId(), "URGE", ownerId, owner.getName(), "业主发起催办", null);
        reminderService.create(ownerId, "FEEDBACK_URGED", "催办已发送", "您的催办已发送，请耐心等待处理", "OWNER_FEEDBACK", saved.getId());
        return toOwnerSummary(saved, owner);
    }

    @Transactional
    public Map<String, Object> ownerComment(Long ownerId, Long feedbackId, String contentText) {
        UserEntity owner = requireOwner(ownerId);
        OwnerFeedbackEntity feedback = ownerFeedbackRepository.findByIdAndOwnerId(feedbackId, ownerId)
            .orElseThrow(() -> new BizException("OWNER_FEEDBACK_NOT_FOUND", "投诉记录不存在"));
        if (contentText == null || contentText.isBlank()) {
            throw new BizException("OWNER_FEEDBACK_COMMENT_REQUIRED", "追加内容不能为空");
        }
        String normalizedComment = contentText.trim();
        appendProgress(feedback.getId(), "OWNER_COMMENT", ownerId, owner.getName(), normalizedComment, null);
        syncOwnerCommentToWorkOrder(feedback, ownerId, normalizedComment);
        feedback.setUpdatedAt(Instant.now());
        ownerFeedbackRepository.save(feedback);
        return toDetail(feedback, owner);
    }

    @Transactional
    public Map<String, Object> ownerEvaluate(Long ownerId, Long feedbackId, Integer star, String evaluateText) {
        UserEntity owner = requireOwner(ownerId);
        OwnerFeedbackEntity feedback = ownerFeedbackRepository.findByIdAndOwnerId(feedbackId, ownerId)
            .orElseThrow(() -> new BizException("OWNER_FEEDBACK_NOT_FOUND", "投诉记录不存在"));
        if (!List.of("REPLIED", "CLOSED").contains(feedback.getStatusCode())) {
            throw new BizException("OWNER_FEEDBACK_EVALUATE_FORBIDDEN", "当前状态不允许评价");
        }
        if (star == null || star < 1 || star > 5) {
            throw new BizException("OWNER_FEEDBACK_EVALUATE_STAR_INVALID", "评分必须在1到5分之间");
        }
        feedback.setEvaluateStar(star);
        feedback.setEvaluateText(trimToNull(evaluateText));
        feedback.setEvaluatedAt(Instant.now());
        if ("REPLIED".equals(feedback.getStatusCode())) {
            feedback.setStatusCode("CLOSED");
            feedback.setClosedAt(Instant.now());
        }
        feedback.setUpdatedAt(Instant.now());
        OwnerFeedbackEntity saved = ownerFeedbackRepository.save(feedback);
        appendProgress(saved.getId(), "EVALUATE", ownerId, owner.getName(), "业主完成评价，评分：" + star + "星", null);
        return toDetail(saved, owner);
    }

    public PagedResponse<Map<String, Object>> adminList(
        String status,
        String typeCode,
        String urgencyCode,
        String keyword,
        String locationKeyword,
        String quickFilter,
        int page,
        int size
    ) {
        String normalizedStatus = status == null || status.isBlank() ? null : normalizeType(status, STATUS_TYPES, "状态值不合法");
        String normalizedType = typeCode == null || typeCode.isBlank() ? null : normalizeType(typeCode, FEEDBACK_TYPES, "类型不合法");
        String normalizedUrgency = urgencyCode == null || urgencyCode.isBlank() ? null : normalizeType(urgencyCode, URGENCY_TYPES, "紧急程度不合法");
        Specification<OwnerFeedbackEntity> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (normalizedStatus != null) {
                predicates.add(cb.equal(root.get("statusCode"), normalizedStatus));
            }
            if (normalizedType != null) {
                predicates.add(cb.equal(root.get("typeCode"), normalizedType));
            }
            if (normalizedUrgency != null) {
                predicates.add(cb.equal(root.get("urgencyCode"), normalizedUrgency));
            }
            if (keyword != null && !keyword.isBlank()) {
                String like = "%" + keyword.trim() + "%";
                predicates.add(cb.or(
                    cb.like(root.get("title"), like),
                    cb.like(root.get("contentText"), like),
                    cb.like(root.get("feedbackNo"), like)
                ));
            }
            if (locationKeyword != null && !locationKeyword.isBlank()) {
                predicates.add(cb.like(root.get("locationText"), "%" + locationKeyword.trim() + "%"));
            }
            if (quickFilter != null && !quickFilter.isBlank()) {
                String qf = quickFilter.trim().toUpperCase();
                if ("TODAY_NEW".equals(qf)) {
                    Instant start = LocalDate.now(ZoneId.of("Asia/Shanghai")).atStartOfDay(ZoneId.of("Asia/Shanghai")).toInstant();
                    predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), start));
                } else if ("PENDING".equals(qf)) {
                    predicates.add(root.get("statusCode").in(List.of("PENDING", "ACCEPTED", "PROCESSING")));
                } else if ("OVERTIME".equals(qf)) {
                    predicates.add(cb.lessThan(root.get("createdAt"), Instant.now().minusSeconds(24 * 3600L)));
                    predicates.add(cb.not(root.get("statusCode").in(List.of("CLOSED", "REJECTED"))));
                }
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200), Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = ownerFeedbackRepository.findAll(specification, pageable);
        List<Map<String, Object>> content = result.getContent().stream().map(row -> toAdminSummary(row)).toList();
        return new PagedResponse<>(content, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(), result.isFirst(), result.isLast());
    }

    public Map<String, Object> adminDetail(Long feedbackId) {
        OwnerFeedbackEntity feedback = requireFeedback(feedbackId);
        return toDetail(feedback, null);
    }

    @Transactional
    public Map<String, Object> adminAccept(Long feedbackId, Long operatorId, Long assigneeId, String assigneeName, String noteText) {
        OwnerFeedbackEntity feedback = requireFeedback(feedbackId);
        feedback.setStatusCode("ACCEPTED");
        if (assigneeId != null && assigneeId > 0) {
            feedback.setAssigneeId(assigneeId);
            feedback.setAssigneeName(trimToNull(assigneeName));
        }
        feedback.setUpdatedAt(Instant.now());
        OwnerFeedbackEntity saved = ownerFeedbackRepository.save(feedback);
        appendProgress(saved.getId(), "ACCEPT", operatorId, null, buildAssignProgressContent(assigneeId, assigneeName, noteText), null);
        reminderService.create(saved.getOwnerId(), "FEEDBACK_ACCEPTED", "投诉建议已受理", "您的投诉建议已受理，请耐心等待处理", "OWNER_FEEDBACK", saved.getId());
        return toAdminSummary(saved);
    }

    @Transactional
    public Map<String, Object> adminAssign(Long feedbackId, Long operatorId, Long assigneeId, String assigneeName, String noteText) {
        OwnerFeedbackEntity feedback = requireFeedback(feedbackId);
        if (assigneeId == null || assigneeId <= 0) {
            throw new BizException("OWNER_FEEDBACK_ASSIGNEE_REQUIRED", "负责人不能为空");
        }
        feedback.setAssigneeId(assigneeId);
        feedback.setAssigneeName(trimToNull(assigneeName));
        if ("PENDING".equals(feedback.getStatusCode())) {
            feedback.setStatusCode("ACCEPTED");
        }
        feedback.setUpdatedAt(Instant.now());
        OwnerFeedbackEntity saved = ownerFeedbackRepository.save(feedback);
        appendProgress(saved.getId(), "ASSIGN", operatorId, null, buildAssignProgressContent(assigneeId, assigneeName, noteText), null);
        return toAdminSummary(saved);
    }

    @Transactional
    public Map<String, Object> adminProcess(Long feedbackId, Long operatorId, String operatorName, String contentText, String nextStatus, List<String> attachmentUrls) {
        OwnerFeedbackEntity feedback = requireFeedback(feedbackId);
        if (contentText == null || contentText.isBlank()) {
            throw new BizException("OWNER_FEEDBACK_PROCESS_CONTENT_REQUIRED", "处理内容不能为空");
        }
        String normalizedStatus = nextStatus == null || nextStatus.isBlank()
            ? "PROCESSING"
            : normalizeType(nextStatus, STATUS_TYPES, "状态值不合法");
        feedback.setStatusCode(normalizedStatus);
        feedback.setUpdatedAt(Instant.now());
        OwnerFeedbackEntity saved = ownerFeedbackRepository.save(feedback);
        appendProgress(saved.getId(), "PROCESS", operatorId, operatorName, contentText.trim(), attachmentUrls);
        reminderService.create(saved.getOwnerId(), "FEEDBACK_PROGRESS", "投诉建议处理进度更新", "您的投诉建议有新的处理进度，请及时查看", "OWNER_FEEDBACK", saved.getId());
        return toAdminSummary(saved);
    }

    @Transactional
    public Map<String, Object> adminReply(Long feedbackId, Long operatorId, String operatorName, String contentText, Boolean privateReply, List<String> attachmentUrls) {
        OwnerFeedbackEntity feedback = requireFeedback(feedbackId);
        if (contentText == null || contentText.isBlank()) {
            throw new BizException("OWNER_FEEDBACK_REPLY_CONTENT_REQUIRED", "回复内容不能为空");
        }
        feedback.setReplyText(contentText.trim());
        feedback.setReplyPrivateFlag(Boolean.TRUE.equals(privateReply));
        feedback.setStatusCode("REPLIED");
        feedback.setUpdatedAt(Instant.now());
        OwnerFeedbackEntity saved = ownerFeedbackRepository.save(feedback);
        appendProgress(saved.getId(), "REPLY", operatorId, operatorName, contentText.trim(), attachmentUrls);
        reminderService.create(saved.getOwnerId(), "FEEDBACK_REPLIED", "投诉建议已回复", "您的投诉建议已收到物业回复，请及时查看", "OWNER_FEEDBACK", saved.getId());
        return toAdminSummary(saved);
    }

    @Transactional
    public Map<String, Object> adminClose(Long feedbackId, Long operatorId, String operatorName, String summaryText) {
        OwnerFeedbackEntity feedback = requireFeedback(feedbackId);
        feedback.setStatusCode("CLOSED");
        feedback.setClosedAt(Instant.now());
        feedback.setClosedBy(operatorId);
        feedback.setUpdatedAt(Instant.now());
        OwnerFeedbackEntity saved = ownerFeedbackRepository.save(feedback);
        appendProgress(saved.getId(), "CLOSE", operatorId, operatorName, trimToNull(summaryText), null);
        reminderService.create(saved.getOwnerId(), "FEEDBACK_CLOSED", "投诉建议已关闭", "您的投诉建议已完成处理并关闭", "OWNER_FEEDBACK", saved.getId());
        return toAdminSummary(saved);
    }

    @Transactional
    public Map<String, Object> adminReject(Long feedbackId, Long operatorId, String operatorName, String reasonText) {
        OwnerFeedbackEntity feedback = requireFeedback(feedbackId);
        if (reasonText == null || reasonText.isBlank()) {
            throw new BizException("OWNER_FEEDBACK_REJECT_REASON_REQUIRED", "驳回原因不能为空");
        }
        feedback.setStatusCode("REJECTED");
        feedback.setRejectReason(reasonText.trim());
        feedback.setUpdatedAt(Instant.now());
        OwnerFeedbackEntity saved = ownerFeedbackRepository.save(feedback);
        appendProgress(saved.getId(), "REJECT", operatorId, operatorName, reasonText.trim(), null);
        reminderService.create(saved.getOwnerId(), "FEEDBACK_REJECTED", "投诉建议已驳回", "您的投诉建议已被驳回，原因：" + reasonText.trim(), "OWNER_FEEDBACK", saved.getId());
        return toAdminSummary(saved);
    }

    @Transactional
    public int adminBatchAssign(List<Long> ids, Long operatorId, Long assigneeId, String assigneeName, String noteText) {
        if (ids == null || ids.isEmpty()) {
            throw new BizException("OWNER_FEEDBACK_BATCH_EMPTY", "请先选择需要批量处理的记录");
        }
        int count = 0;
        for (Long id : ids.stream().distinct().toList()) {
            adminAssign(id, operatorId, assigneeId, assigneeName, noteText);
            count++;
        }
        return count;
    }

    @Transactional
    public int adminBatchClose(List<Long> ids, Long operatorId, String operatorName, String summaryText) {
        if (ids == null || ids.isEmpty()) {
            throw new BizException("OWNER_FEEDBACK_BATCH_EMPTY", "请先选择需要批量处理的记录");
        }
        int count = 0;
        for (Long id : ids.stream().distinct().toList()) {
            adminClose(id, operatorId, operatorName, summaryText);
            count++;
        }
        return count;
    }

    @Transactional
    public Map<String, Object> convertToWorkOrder(Long feedbackId, Long operatorId) {
        OwnerFeedbackEntity feedback = requireFeedback(feedbackId);
        if (List.of("CLOSED", "REJECTED").contains(feedback.getStatusCode())) {
            throw new BizException("OWNER_FEEDBACK_CONVERT_FORBIDDEN", "已关闭或已驳回的记录不能转工单");
        }
        WorkOrderCreateRequest request = new WorkOrderCreateRequest();
        request.setOwnerId(feedback.getOwnerId());
        request.setCategory(convertCategory(feedback.getTypeCode()));
        request.setContentText(feedback.getTitle() + " | " + feedback.getContentText());
        request.setLocationText(feedback.getLocationText() == null ? "业主未填写具体位置" : feedback.getLocationText());
        request.setImageUrls(readMediaUrls(feedback.getMediaJson()));
        var workOrder = workOrderService.create(request);
        feedback.setStatusCode("PROCESSING");
        feedback.setWorkOrderId(workOrder.getId());
        feedback.setUpdatedAt(Instant.now());
        ownerFeedbackRepository.save(feedback);
        appendProgress(feedback.getId(), "TO_WORK_ORDER", operatorId, null, "已转为工单：" + workOrder.getCode(), null);
        return Map.of("feedbackId", feedback.getId(), "workOrderId", workOrder.getId(), "workOrderCode", workOrder.getCode());
    }

    public Map<String, Object> adminStatsSummary(Instant from, Instant to) {
        List<OwnerFeedbackEntity> rows = queryByTimeRange(from, to);
        long total = rows.size();
        long complaints = rows.stream().filter(x -> "COMPLAINT".equals(x.getTypeCode())).count();
        long suggestions = rows.stream().filter(x -> "SUGGESTION".equals(x.getTypeCode())).count();
        long reports = rows.stream().filter(x -> "REPORT".equals(x.getTypeCode())).count();
        long praises = rows.stream().filter(x -> "PRAISE".equals(x.getTypeCode())).count();
        long closedCount = rows.stream().filter(x -> "CLOSED".equals(x.getStatusCode())).count();
        long overtimeCount = rows.stream().filter(this::isOvertime).count();
        double avgStar = rows.stream()
            .filter(x -> x.getEvaluateStar() != null)
            .mapToInt(OwnerFeedbackEntity::getEvaluateStar)
            .average()
            .orElse(0d);

        double avgProcessHours = rows.stream()
            .filter(x -> x.getClosedAt() != null && x.getCreatedAt() != null)
            .mapToLong(x -> java.time.Duration.between(x.getCreatedAt(), x.getClosedAt()).toHours())
            .average()
            .orElse(0d);

        return Map.of(
            "totalCount", total,
            "complaintCount", complaints,
            "suggestionCount", suggestions,
            "reportCount", reports,
            "praiseCount", praises,
            "closedCount", closedCount,
            "overtimeCount", overtimeCount,
            "averageProcessHours", avgProcessHours,
            "averageStar", avgStar
        );
    }

    public List<Map<String, Object>> adminStatsTrend(Instant from, Instant to, String granularity) {
        List<OwnerFeedbackEntity> rows = queryByTimeRange(from, to);
        String g = granularity == null || granularity.isBlank() ? "DAY" : granularity.trim().toUpperCase();
        Map<String, Long> grouped = rows.stream().collect(Collectors.groupingBy(x -> {
            Instant t = x.getCreatedAt();
            var z = t.atZone(ZoneId.of("Asia/Shanghai"));
            if ("MONTH".equals(g)) {
                return z.format(DateTimeFormatter.ofPattern("yyyy-MM"));
            }
            if ("WEEK".equals(g)) {
                return z.getYear() + "-W" + String.format("%02d", z.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR));
            }
            return z.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        }, Collectors.counting()));
        return grouped.entrySet().stream().sorted(Map.Entry.comparingByKey()).map(entry ->   Map.<String, Object>of(
            "bucket", entry.getKey(),
            "count", entry.getValue()
        )).toList();
    }

    public List<Map<String, Object>> adminStatsTypeDistribution(Instant from, Instant to) {
        List<OwnerFeedbackEntity> rows = queryByTimeRange(from, to);
        Map<String, Long> grouped = rows.stream().collect(Collectors.groupingBy(OwnerFeedbackEntity::getTypeCode, Collectors.counting()));
        return grouped.entrySet().stream().map(entry ->  Map.<String, Object>of("typeCode", entry.getKey(), "count", entry.getValue())).toList();
    }

    public List<Map<String, Object>> adminStatsHotspots(Instant from, Instant to) {
        List<OwnerFeedbackEntity> rows = queryByTimeRange(from, to);
        Map<String, Long> grouped = rows.stream()
            .collect(Collectors.groupingBy(x -> x.getLocationText() == null || x.getLocationText().isBlank() ? "未填写位置" : x.getLocationText(), Collectors.counting()));
        return grouped.entrySet().stream()
            .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
            .limit(10)
            .map(entry ->  Map.<String, Object>of("location", entry.getKey(), "count", entry.getValue()))
            .toList();
    }

    public List<Map<String, Object>> adminStatsStaffBenchmark(Instant from, Instant to) {
        List<OwnerFeedbackEntity> rows = queryByTimeRange(from, to).stream()
            .filter(x -> x.getAssigneeId() != null)
            .toList();
        Map<Long, List<OwnerFeedbackEntity>> grouped = rows.stream().collect(Collectors.groupingBy(OwnerFeedbackEntity::getAssigneeId));
        List<Map<String, Object>> result = new ArrayList<>();
        for (var entry : grouped.entrySet()) {
            Long staffId = entry.getKey();
            List<OwnerFeedbackEntity> staffRows = entry.getValue();
            String staffName = staffRows.stream()
                .map(OwnerFeedbackEntity::getAssigneeName)
                .filter(x -> x != null && !x.isBlank())
                .findFirst()
                .orElse("员工" + staffId);
            long handledCount = staffRows.size();
            long closedCount = staffRows.stream().filter(x -> "CLOSED".equals(x.getStatusCode())).count();
            double avgStar = staffRows.stream()
                .filter(x -> x.getEvaluateStar() != null)
                .mapToInt(OwnerFeedbackEntity::getEvaluateStar)
                .average()
                .orElse(0d);
            double avgHours = staffRows.stream()
                .filter(x -> x.getClosedAt() != null && x.getCreatedAt() != null)
                .mapToLong(x -> java.time.Duration.between(x.getCreatedAt(), x.getClosedAt()).toHours())
                .average()
                .orElse(0d);
            result.add(Map.of(
                "staffId", staffId,
                "staffName", staffName,
                "handledCount", handledCount,
                "closedCount", closedCount,
                "averageStar", avgStar,
                "averageHours", avgHours
            ));
        }
        result.sort((a, b) -> {
            int cmpHour = Double.compare(((Number) a.get("averageHours")).doubleValue(), ((Number) b.get("averageHours")).doubleValue());
            if (cmpHour != 0) {
                return cmpHour;
            }
            int cmpStar = Double.compare(((Number) b.get("averageStar")).doubleValue(), ((Number) a.get("averageStar")).doubleValue());
            if (cmpStar != 0) {
                return cmpStar;
            }
            return Long.compare(((Number) b.get("handledCount")).longValue(), ((Number) a.get("handledCount")).longValue());
        });
        return result;
    }

    public List<Map<String, Object>> adminListTypeConfig(Boolean enabledOnly) {
        List<OwnerFeedbackTypeConfigEntity> rows = Boolean.TRUE.equals(enabledOnly)
            ? ownerFeedbackTypeConfigRepository.findByEnabledOrderBySortNoAscCreatedAtAsc(true)
            : ownerFeedbackTypeConfigRepository.findAllByOrderBySortNoAscCreatedAtAsc();
        return rows.stream().map(item ->  Map.<String, Object>of(
            "id", item.getId(),
            "typeCode", item.getTypeCode(),
            "subTypeCode", item.getSubTypeCode(),
            "subTypeName", item.getSubTypeName(),
            "enabled", item.isEnabled(),
            "sortNo", item.getSortNo()
        )).toList();
    }

    public List<Map<String, Object>> ownerListEnabledTypeConfig() {
        return adminListTypeConfig(true);
    }

    public List<Map<String, Object>> ownerListEnabledReplyTemplates() {
        return adminListReplyTemplates(true);
    }

    @Transactional
    public Map<String, Object> adminSaveTypeConfig(Long id, String typeCode, String subTypeCode, String subTypeName, Boolean enabled, Integer sortNo) {
        if (typeCode == null || typeCode.isBlank() || subTypeCode == null || subTypeCode.isBlank() || subTypeName == null || subTypeName.isBlank()) {
            throw new BizException("OWNER_FEEDBACK_TYPE_CONFIG_INVALID", "类型配置参数不完整");
        }
        String t = normalizeType(typeCode, FEEDBACK_TYPES, "类型不合法");
        OwnerFeedbackTypeConfigEntity row = id == null
            ? ownerFeedbackTypeConfigRepository.findByTypeCodeAndSubTypeCode(t, subTypeCode.trim().toUpperCase()).orElseGet(OwnerFeedbackTypeConfigEntity::new)
            : ownerFeedbackTypeConfigRepository.findById(id).orElseThrow(() -> new BizException("OWNER_FEEDBACK_TYPE_CONFIG_NOT_FOUND", "类型配置不存在"));
        row.setTypeCode(t);
        row.setSubTypeCode(subTypeCode.trim().toUpperCase());
        row.setSubTypeName(subTypeName.trim());
        row.setEnabled(enabled == null || enabled);
        row.setSortNo(sortNo == null ? 100 : sortNo);
        row.setUpdatedAt(Instant.now());
        if (row.getCreatedAt() == null) {
            row.setCreatedAt(Instant.now());
        }
        OwnerFeedbackTypeConfigEntity saved = ownerFeedbackTypeConfigRepository.save(row);
        return Map.of("id", saved.getId());
    }

    public List<Map<String, Object>> adminListProcessConfig() {
        return ownerFeedbackProcessConfigRepository.findAll().stream().map(item ->  Map.<String, Object>of(
            "id", item.getId(),
            "typeCode", item.getTypeCode(),
            "limitHours", item.getLimitHours(),
            "urgeMaxCount", item.getUrgeMaxCount(),
            "overtimeAutoRemind", item.isOvertimeAutoRemind(),
            "overtimeAutoEscalate", item.isOvertimeAutoEscalate()
        )).toList();
    }

    @Transactional
    public Map<String, Object> adminSaveProcessConfig(String typeCode, Integer limitHours, Integer urgeMaxCount, Boolean overtimeAutoRemind, Boolean overtimeAutoEscalate) {
        String t = normalizeType(typeCode, FEEDBACK_TYPES, "类型不合法");
        OwnerFeedbackProcessConfigEntity row = ownerFeedbackProcessConfigRepository.findByTypeCode(t).orElseGet(OwnerFeedbackProcessConfigEntity::new);
        row.setTypeCode(t);
        row.setLimitHours(limitHours == null || limitHours <= 0 ? 24 : limitHours);
        row.setUrgeMaxCount(urgeMaxCount == null || urgeMaxCount <= 0 ? 10 : urgeMaxCount);
        row.setOvertimeAutoRemind(overtimeAutoRemind == null || overtimeAutoRemind);
        row.setOvertimeAutoEscalate(Boolean.TRUE.equals(overtimeAutoEscalate));
        row.setUpdatedAt(Instant.now());
        if (row.getCreatedAt() == null) {
            row.setCreatedAt(Instant.now());
        }
        OwnerFeedbackProcessConfigEntity saved = ownerFeedbackProcessConfigRepository.save(row);
        return Map.of("id", saved.getId());
    }

    public List<Map<String, Object>> adminListReplyTemplates(Boolean enabledOnly) {
        List<OwnerFeedbackReplyTemplateEntity> rows = Boolean.TRUE.equals(enabledOnly)
                ? ownerFeedbackReplyTemplateRepository.findByEnabledOrderBySortNoAscCreatedAtAsc(true)
                : ownerFeedbackReplyTemplateRepository.findAllByOrderBySortNoAscCreatedAtAsc();

        return rows.stream()
                .map(item -> Map.<String, Object>of(
                        "id", item.getId(),
                        "templateName", item.getTemplateName(),
                        "templateText", item.getTemplateText(),
                        "enabled", item.isEnabled(),
                        "sortNo", item.getSortNo()
                ))
                .toList();
    }


    @Transactional
    public Map<String, Object> adminSaveReplyTemplate(Long id, String templateName, String templateText, Boolean enabled, Integer sortNo) {
        if (templateName == null || templateName.isBlank() || templateText == null || templateText.isBlank()) {
            throw new BizException("OWNER_FEEDBACK_TEMPLATE_INVALID", "回复模板参数不完整");
        }
        OwnerFeedbackReplyTemplateEntity row = id == null
            ? new OwnerFeedbackReplyTemplateEntity()
            : ownerFeedbackReplyTemplateRepository.findById(id).orElseThrow(() -> new BizException("OWNER_FEEDBACK_TEMPLATE_NOT_FOUND", "回复模板不存在"));
        row.setTemplateName(templateName.trim());
        row.setTemplateText(templateText.trim());
        row.setEnabled(enabled == null || enabled);
        row.setSortNo(sortNo == null ? 100 : sortNo);
        row.setUpdatedAt(Instant.now());
        if (row.getCreatedAt() == null) {
            row.setCreatedAt(Instant.now());
        }
        OwnerFeedbackReplyTemplateEntity saved = ownerFeedbackReplyTemplateRepository.save(row);
        return Map.of("id", saved.getId());
    }

    private OwnerFeedbackEntity requireFeedback(Long feedbackId) {
        return ownerFeedbackRepository.findById(feedbackId)
            .orElseThrow(() -> new BizException("OWNER_FEEDBACK_NOT_FOUND", "投诉记录不存在"));
    }

    private void syncOwnerCommentToWorkOrder(OwnerFeedbackEntity feedback, Long ownerId, String commentText) {
        Long workOrderId = resolveLinkedWorkOrderId(feedback);
        if (workOrderId == null || workOrderId <= 0) {
            return;
        }

        ProcessLogCreateRequest request = new ProcessLogCreateRequest();
        request.setOperatorId(ownerId);
        request.setContentText("业主追加信息：" + commentText);
        request.setMediaUrls(List.of());

        try {
            workOrderService.addProcessLog(workOrderId, request);
        } catch (BizException ex) {
            if ("INVALID_STATUS".equals(ex.getCode()) || "WORK_ORDER_NOT_FOUND".equals(ex.getCode())) {
                return;
            }
            throw ex;
        }
    }

    private Long resolveLinkedWorkOrderId(OwnerFeedbackEntity feedback) {
        if (feedback.getWorkOrderId() != null && feedback.getWorkOrderId() > 0) {
            return feedback.getWorkOrderId();
        }

        OwnerFeedbackProgressEntity progress = ownerFeedbackProgressRepository
            .findFirstByFeedbackIdAndActionTypeOrderByCreatedAtDesc(feedback.getId(), "TO_WORK_ORDER")
            .orElse(null);
        if (progress == null || progress.getContentText() == null || progress.getContentText().isBlank()) {
            return null;
        }

        Matcher matcher = WORK_ORDER_CODE_PATTERN.matcher(progress.getContentText());
        if (!matcher.find()) {
            return null;
        }

        String code = matcher.group().toUpperCase();
        return workOrderRepository.findByCode(code)
            .map(workOrder -> {
                feedback.setWorkOrderId(workOrder.getId());
                return workOrder.getId();
            })
            .orElse(null);
    }

    private UserEntity requireOwner(Long ownerId) {
        if (ownerId == null || ownerId <= 0) {
            throw new BizException("OWNER_FEEDBACK_OWNER_REQUIRED", "业主ID不能为空");
        }
        UserEntity owner = userRepository.findById(ownerId)
            .orElseThrow(() -> new BizException("OWNER_FEEDBACK_OWNER_NOT_FOUND", "业主不存在"));
        if (!"OWNER".equalsIgnoreCase(owner.getRole())) {
            throw new BizException("OWNER_FEEDBACK_OWNER_INVALID", "当前用户不是业主");
        }
        return owner;
    }

    private void appendProgress(Long feedbackId, String actionType, Long operatorId, String operatorName, String contentText, List<String> attachmentUrls) {
        OwnerFeedbackProgressEntity progress = new OwnerFeedbackProgressEntity();
        progress.setFeedbackId(feedbackId);
        progress.setActionType(actionType);
        progress.setOperatorId(operatorId);
        progress.setOperatorName(trimToNull(operatorName));
        progress.setContentText(trimToNull(contentText));
        progress.setAttachmentJson(writeJson(attachmentUrls == null ? List.of() : attachmentUrls));
        progress.setCreatedAt(Instant.now());
        progress.setUpdatedAt(Instant.now());
        ownerFeedbackProgressRepository.save(progress);
    }

    private String normalizeType(String value, List<String> whitelist, String message) {
        return normalizeType(value, whitelist, message, null);
    }

    private List<OwnerFeedbackEntity> queryByTimeRange(Instant from, Instant to) {
        Specification<OwnerFeedbackEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
        return ownerFeedbackRepository.findAll(spec);
    }

    private boolean isOvertime(OwnerFeedbackEntity row) {
        int limitHours = ownerFeedbackProcessConfigRepository.findByTypeCode(row.getTypeCode()).map(OwnerFeedbackProcessConfigEntity::getLimitHours).orElse(24);
        Instant deadline = row.getCreatedAt().plusSeconds(limitHours * 3600L);
        if ("CLOSED".equals(row.getStatusCode()) && row.getClosedAt() != null) {
            return row.getClosedAt().isAfter(deadline);
        }
        return Instant.now().isAfter(deadline) && !List.of("CLOSED", "REJECTED").contains(row.getStatusCode());
    }

    private WorkOrderCategory convertCategory(String typeCode) {
        if ("COMPLAINT".equals(typeCode) || "REPORT".equals(typeCode)) {
            return WorkOrderCategory.COMPLAINT;
        }
        if ("SUGGESTION".equals(typeCode)) {
            return WorkOrderCategory.SUGGESTION;
        }
        if ("PRAISE".equals(typeCode)) {
            return WorkOrderCategory.PRAISE;
        }
        return WorkOrderCategory.HELP;
    }

    private List<String> readMediaUrls(String json) {
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            List<?> data = objectMapper.readValue(json, List.class);
            return data.stream().map(String::valueOf).toList();
        } catch (JsonProcessingException e) {
            return new ArrayList<>();
        }
    }

    private String normalizeType(String value, List<String> whitelist, String message, String defaultValue) {
        if (value == null || value.isBlank()) {
            if (defaultValue != null) {
                return defaultValue;
            }
            throw new BizException("OWNER_FEEDBACK_TYPE_INVALID", message);
        }
        String normalized = value.trim().toUpperCase();
        if (!whitelist.contains(normalized)) {
            throw new BizException("OWNER_FEEDBACK_TYPE_INVALID", message);
        }
        return normalized;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private String buildAssignProgressContent(Long assigneeId, String assigneeName, String noteText) {
        String note = trimToNull(noteText);
        if (assigneeId == null || assigneeId <= 0) {
            return note;
        }
        String targetName = trimToNull(assigneeName);
        String assigneeLabel = targetName == null ? ("员工#" + assigneeId) : targetName;
        if (note == null) {
            return "分派给：" + assigneeLabel;
        }
        return "分派给：" + assigneeLabel + "；备注：" + note;
    }

    private String writeJson(Object data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }

    private Object readJsonArray(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, List.class);
        } catch (JsonProcessingException e) {
            return List.of();
        }
    }

    private String buildFeedbackNo() {
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Shanghai"));
        String timestamp = now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        return "FB" + timestamp + UUID.randomUUID().toString().replace("-", "").substring(0, 4).toUpperCase();
    }

    private Map<String, Object> toOwnerSummary(OwnerFeedbackEntity row, UserEntity owner) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", row.getId());
        map.put("feedbackNo", row.getFeedbackNo());
        map.put("typeCode", row.getTypeCode());
        map.put("subTypeCode", row.getSubTypeCode());
        map.put("title", row.getTitle());
        map.put("contentText", row.getContentText());
        map.put("locationText", row.getLocationText());
        map.put("anonymousFlag", row.isAnonymousFlag());
        map.put("confidentialFlag", row.isConfidentialFlag());
        map.put("mediaUrls", readJsonArray(row.getMediaJson()));
        map.put("expectedTimeCode", row.getExpectedTimeCode());
        map.put("urgencyCode", row.getUrgencyCode());
        map.put("statusCode", row.getStatusCode());
        map.put("assigneeId", row.getAssigneeId());
        map.put("assigneeName", row.getAssigneeName());
        map.put("urgeCount", row.getUrgeCount());
        map.put("lastUrgeAt", row.getLastUrgeAt());
        map.put("replyText", row.getReplyText());
        map.put("replyPrivateFlag", row.isReplyPrivateFlag());
        map.put("evaluateStar", row.getEvaluateStar());
        map.put("evaluateText", row.getEvaluateText());
        map.put("evaluatedAt", row.getEvaluatedAt());
        map.put("workOrderId", row.getWorkOrderId());
        map.put("createdAt", row.getCreatedAt());
        map.put("updatedAt", row.getUpdatedAt());
        map.put("ownerName", owner == null ? null : owner.getName());
        map.put("ownerMobile", owner == null ? null : owner.getMobile());
        return map;
    }

    private Map<String, Object> toAdminSummary(OwnerFeedbackEntity row) {
        UserEntity owner = userRepository.findById(row.getOwnerId()).orElse(null);
        Map<String, Object> map = toOwnerSummary(row, owner);
        if (row.isAnonymousFlag() || row.isConfidentialFlag()) {
            map.put("ownerName", row.isAnonymousFlag() ? "匿名用户" : (owner == null ? null : owner.getName()));
            map.put("ownerMobile", row.isConfidentialFlag() ? "已保密" : (owner == null ? null : owner.getMobile()));
        }
        return map;
    }

    private Map<String, Object> toDetail(OwnerFeedbackEntity row, UserEntity ownerIfKnown) {
        Map<String, Object> detail = ownerIfKnown == null ? toAdminSummary(row) : toOwnerSummary(row, ownerIfKnown);
        List<Map<String, Object>> progress = ownerFeedbackProgressRepository.findByFeedbackIdOrderByCreatedAtAsc(row.getId()).stream().map(item -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", item.getId());
            map.put("feedbackId", item.getFeedbackId());
            map.put("actionType", item.getActionType());
            map.put("operatorId", item.getOperatorId());
            map.put("operatorName", item.getOperatorName());
            map.put("contentText", item.getContentText());
            map.put("attachments", readJsonArray(item.getAttachmentJson()));
            map.put("createdAt", item.getCreatedAt());
            return map;
        }).toList();
        detail.put("progressList", progress);
        return detail;
    }
}



