package com.onecommunity.property.application.service;

import com.onecommunity.property.application.service.audit.AuditWriteRequest;
import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.controller.dto.StaffRatingRankItem;
import com.onecommunity.property.controller.dto.StaffRatingTrendItem;
import com.onecommunity.property.controller.dto.WorkOrderEvalTagResponse;
import com.onecommunity.property.controller.dto.WorkOrderEvalTagUpsertRequest;
import com.onecommunity.property.controller.dto.WorkOrderRatingSummaryResponse;
import com.onecommunity.property.domain.entity.UserEntity;
import com.onecommunity.property.domain.entity.WorkOrderEvalTagEntity;
import com.onecommunity.property.domain.entity.WorkOrderEvaluationEntity;
import com.onecommunity.property.repository.UserRepository;
import com.onecommunity.property.repository.WorkOrderEvalTagRepository;
import com.onecommunity.property.repository.WorkOrderEvaluationRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkOrderRatingService {

    private final WorkOrderEvaluationRepository evaluationRepository;
    private final WorkOrderEvalTagRepository tagRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final OperatorContextResolver operatorContextResolver;

    public WorkOrderRatingService(WorkOrderEvaluationRepository evaluationRepository,
        WorkOrderEvalTagRepository tagRepository,
        UserRepository userRepository, AuditService auditService,
        OperatorContextResolver operatorContextResolver) {
        this.evaluationRepository = evaluationRepository;
        this.tagRepository = tagRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.operatorContextResolver = operatorContextResolver;
    }

    public List<WorkOrderEvalTagResponse> listTags(Boolean enabledOnly) {
        List<WorkOrderEvalTagEntity> rows;
        if (Boolean.TRUE.equals(enabledOnly)) {
            rows = tagRepository.findByEnabledOrderBySortNoAscCreatedAtAsc(true);
        } else {
            rows = tagRepository.findAllByOrderBySortNoAscCreatedAtAsc();
        }
        return rows.stream().map(this::toTagResponse).toList();
    }

    @Transactional
    public WorkOrderEvalTagResponse createTag(WorkOrderEvalTagUpsertRequest request) {
        String code = normalizeCode(request.getTagCode());
        tagRepository.findByTagCode(code).ifPresent(t -> {
            throw new BizException("WORK_ORDER_EVAL_TAG_DUPLICATED", "tag code already exists");
        });

        WorkOrderEvalTagEntity entity = new WorkOrderEvalTagEntity();
        entity.setTagCode(code);
        entity.setTagName(request.getTagName().trim());
        entity.setSentiment(normalizeSentiment(request.getSentiment()));
        entity.setSortNo(request.getSortNo());
        entity.setEnabled(request.getEnabled() == null || request.getEnabled());
        WorkOrderEvalTagResponse response = toTagResponse(tagRepository.save(entity));
        auditTag("CREATE", response.getId(), response.getTagName(), null, response.getTagName());
        return response;
    }

    @Transactional
    public WorkOrderEvalTagResponse updateTag(Long id, WorkOrderEvalTagUpsertRequest request) {
        WorkOrderEvalTagEntity entity = tagRepository.findById(id)
            .orElseThrow(() -> new BizException("WORK_ORDER_EVAL_TAG_NOT_FOUND", "tag not found"));

        String code = normalizeCode(request.getTagCode());
        tagRepository.findByTagCode(code).ifPresent(t -> {
            if (!Objects.equals(t.getId(), id)) {
                throw new BizException("WORK_ORDER_EVAL_TAG_DUPLICATED", "tag code already exists");
            }
        });

        entity.setTagCode(code);
        entity.setTagName(request.getTagName().trim());
        entity.setSentiment(normalizeSentiment(request.getSentiment()));
        entity.setSortNo(request.getSortNo());
        if (request.getEnabled() != null) {
            entity.setEnabled(request.getEnabled());
        }
        WorkOrderEvalTagResponse response = toTagResponse(tagRepository.save(entity));
        auditTag("UPDATE", response.getId(), response.getTagName(), null, response.getTagName());
        return response;
    }

    @Transactional
    public WorkOrderEvalTagResponse updateTagStatus(Long id, boolean enabled) {
        WorkOrderEvalTagEntity entity = tagRepository.findById(id)
            .orElseThrow(() -> new BizException("WORK_ORDER_EVAL_TAG_NOT_FOUND", "tag not found"));
        entity.setEnabled(enabled);
        WorkOrderEvalTagResponse response = toTagResponse(tagRepository.save(entity));
        auditTag("STATUS_CHANGE", response.getId(), response.getTagName(), null, String.valueOf(enabled));
        return response;
    }

    private void auditTag(String action, Long tagId, String tagName, String before, String after) {
        AuditWriteRequest audit = new AuditWriteRequest();
        Long actorId = operatorContextResolver.actorId();
        if (actorId != null) {
            audit.setActorId(actorId);
        }
        audit.setActorName(operatorContextResolver.actorName());
        audit.setActorRole(operatorContextResolver.actorRole());
        audit.setModule("EVAL_TAG");
        audit.setEventType(action);
        audit.setAction(action);
        audit.setTargetType("TAG");
        audit.setTargetId(tagId);
        audit.setTargetName(tagName);
        audit.setBeforeJson(before == null ? null : "{\"value\":\"" + before + "\"}");
        audit.setAfterJson(after == null ? null : "{\"value\":\"" + after + "\"}");
        auditService.record(audit);
    }

    public PagedResponse<StaffRatingRankItem> ranking(Instant from, Instant to, String department, Long staffId, int page,
        int size) {
        Instant fromTime = from == null ? Instant.now().minus(30, ChronoUnit.DAYS) : from;
        Instant toTime = to == null ? Instant.now() : to;
        List<WorkOrderEvaluationEntity> rows = evaluationRepository.queryForRanking(fromTime, toTime, staffId);

        Map<Long, UserEntity> userMap = userRepository.findAllById(rows.stream()
            .map(WorkOrderEvaluationEntity::getStaffId)
            .filter(Objects::nonNull)
            .distinct()
            .toList()).stream().collect(Collectors.toMap(UserEntity::getId, u -> u));

        Map<Long, MutableRatingStat> grouped = new HashMap<>();
        for (WorkOrderEvaluationEntity row : rows) {
            if (row.getStaffId() == null) {
                continue;
            }
            UserEntity user = userMap.get(row.getStaffId());
            if (user == null) {
                continue;
            }
            if (department != null && !department.isBlank()) {
                if (user.getDepartment() == null || !user.getDepartment().contains(department.trim())) {
                    continue;
                }
            }
            MutableRatingStat stat = grouped.computeIfAbsent(row.getStaffId(), k -> new MutableRatingStat());
            stat.staffId = row.getStaffId();
            stat.staffName = user.getName();
            stat.department = user.getDepartment();
            stat.count++;
            stat.totalStar += row.getStar();
            if (row.getStar() >= 4) {
                stat.positiveCount++;
            }
        }

        List<StaffRatingRankItem> ranking = grouped.values().stream()
            .map(MutableRatingStat::toRankItem)
            .sorted(Comparator.comparing(StaffRatingRankItem::getWeightedScore, Comparator.reverseOrder())
                .thenComparing(StaffRatingRankItem::getEvaluationCount, Comparator.reverseOrder())
                .thenComparing(StaffRatingRankItem::getAverageStar, Comparator.reverseOrder()))
            .toList();

        List<StaffRatingRankItem> withRank = new ArrayList<>();
        for (int i = 0; i < ranking.size(); i++) {
            StaffRatingRankItem item = ranking.get(i);
            item.setRank(i + 1);
            withRank.add(item);
        }

        int fromIndex = Math.max(page, 0) * Math.max(size, 1);
        if (fromIndex >= withRank.size()) {
            return PagedResponse.of(List.of(), page, size, withRank.size());
        }
        int toIndex = Math.min(fromIndex + Math.max(size, 1), withRank.size());
        return PagedResponse.of(withRank.subList(fromIndex, toIndex), page, size, withRank.size());
    }

    public List<StaffRatingTrendItem> trend(Long staffId, int days) {
        if (staffId == null || staffId <= 0) {
            throw new BizException("WORK_ORDER_RATING_STAFF_REQUIRED", "staffId is required");
        }
        int windowDays = days <= 0 ? 30 : Math.min(days, 365);
        Instant from = Instant.now().minus(windowDays, ChronoUnit.DAYS);
        List<WorkOrderEvaluationEntity> rows = evaluationRepository.queryForRanking(from, Instant.now(), staffId);

        Map<LocalDate, MutableRatingStat> dayMap = new LinkedHashMap<>();
        ZoneId zone = ZoneId.systemDefault();
        for (int i = windowDays - 1; i >= 0; i--) {
            dayMap.put(LocalDate.now().minusDays(i), new MutableRatingStat());
        }
        for (WorkOrderEvaluationEntity row : rows) {
            LocalDate day = LocalDate.ofInstant(row.getCreatedAt(), zone);
            MutableRatingStat stat = dayMap.get(day);
            if (stat == null) {
                continue;
            }
            stat.count++;
            stat.totalStar += row.getStar();
            if (row.getStar() >= 4) {
                stat.positiveCount++;
            }
        }

        List<StaffRatingTrendItem> trend = new ArrayList<>();
        dayMap.forEach((date, stat) -> {
            StaffRatingTrendItem item = new StaffRatingTrendItem();
            item.setDate(date);
            item.setEvaluationCount(stat.count);
            if (stat.count == 0) {
                item.setAverageStar(0D);
                item.setPositiveRate(0D);
            } else {
                item.setAverageStar(round2((double) stat.totalStar / stat.count));
                item.setPositiveRate(round4((double) stat.positiveCount / stat.count));
            }
            trend.add(item);
        });
        return trend;
    }

    public WorkOrderRatingSummaryResponse summary(Instant from, Instant to) {
        Instant fromTime = from == null ? Instant.now().minus(30, ChronoUnit.DAYS) : from;
        Instant toTime = to == null ? Instant.now() : to;
        List<WorkOrderEvaluationEntity> rows = evaluationRepository.findByCreatedAtBetween(fromTime, toTime);
        long total = rows.size();
        long positive = rows.stream().filter(e -> e.getStar() != null && e.getStar() >= 4).count();
        double avg = rows.stream().mapToInt(e -> e.getStar() == null ? 0 : e.getStar()).average().orElse(0D);

        WorkOrderRatingSummaryResponse response = new WorkOrderRatingSummaryResponse();
        response.setEvaluationCount(total);
        response.setPositiveCount(positive);
        response.setPositiveRate(total == 0 ? 0D : round4((double) positive / total));
        response.setAverageStar(round2(avg));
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

    private String normalizeCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            throw new BizException("WORK_ORDER_EVAL_TAG_CODE_REQUIRED", "tag code is required");
        }
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeSentiment(String sentiment) {
        if (sentiment == null || sentiment.trim().isEmpty()) {
            throw new BizException("WORK_ORDER_EVAL_TAG_SENTIMENT_REQUIRED", "sentiment is required");
        }
        String value = sentiment.trim().toUpperCase(Locale.ROOT);
        if (!"POSITIVE".equals(value) && !"NEGATIVE".equals(value)) {
            throw new BizException("WORK_ORDER_EVAL_TAG_SENTIMENT_INVALID", "sentiment must be POSITIVE or NEGATIVE");
        }
        return value;
    }

    private static double round2(double value) {
        return Math.round(value * 100D) / 100D;
    }

    private static double round4(double value) {
        return Math.round(value * 10000D) / 10000D;
    }

    private static final class MutableRatingStat {

        private Long staffId;
        private String staffName;
        private String department;
        private long count;
        private long positiveCount;
        private long totalStar;

        private StaffRatingRankItem toRankItem() {
            StaffRatingRankItem item = new StaffRatingRankItem();
            item.setStaffId(staffId);
            item.setStaffName(staffName);
            item.setDepartment(department);
            item.setEvaluationCount(count);
            item.setPositiveCount(positiveCount);
            double avg = count == 0 ? 0D : (double) totalStar / count;
            double rate = count == 0 ? 0D : (double) positiveCount / count;
            item.setAverageStar(round2(avg));
            item.setPositiveRate(round4(rate));
            item.setWeightedScore(round4(avg * Math.log(1 + count)));
            return item;
        }
    }
}
