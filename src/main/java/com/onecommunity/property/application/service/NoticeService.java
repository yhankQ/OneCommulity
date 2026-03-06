package com.onecommunity.property.application.service;

import com.onecommunity.property.application.service.audit.AuditWriteRequest;
import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.NoticeCloneRequest;
import com.onecommunity.property.controller.dto.NoticeCreateRequest;
import com.onecommunity.property.controller.dto.NoticeRepublishRequest;
import com.onecommunity.property.domain.entity.NoticeAttachmentEntity;
import com.onecommunity.property.domain.entity.NoticeEntity;
import com.onecommunity.property.domain.entity.NoticeOperationLogEntity;
import com.onecommunity.property.domain.entity.NoticeReceiptEntity;
import com.onecommunity.property.domain.entity.NoticeTargetEntity;
import com.onecommunity.property.domain.entity.UserEntity;
import com.onecommunity.property.domain.model.NoticeLevel;
import com.onecommunity.property.domain.model.NoticeReceiptType;
import com.onecommunity.property.domain.model.NoticeStatus;
import com.onecommunity.property.infrastructure.push.WsNotifier;
import com.onecommunity.property.repository.NoticeAttachmentRepository;
import com.onecommunity.property.repository.NoticeOperationLogRepository;
import com.onecommunity.property.repository.NoticeReceiptRepository;
import com.onecommunity.property.repository.NoticeRepository;
import com.onecommunity.property.repository.NoticeTargetRepository;
import com.onecommunity.property.repository.UserRepository;
import jakarta.persistence.criteria.Predicate;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class NoticeService {

    private final NoticeRepository noticeRepository;
    private final NoticeTargetRepository noticeTargetRepository;
    private final NoticeReceiptRepository noticeReceiptRepository;
    private final NoticeAttachmentRepository noticeAttachmentRepository;
    private final NoticeOperationLogRepository noticeOperationLogRepository;
    private final UserRepository userRepository;
    private final WsNotifier wsNotifier;
    private final AuditService auditService;

    public NoticeService(NoticeRepository noticeRepository, NoticeTargetRepository noticeTargetRepository,
        NoticeReceiptRepository noticeReceiptRepository, NoticeAttachmentRepository noticeAttachmentRepository,
        NoticeOperationLogRepository noticeOperationLogRepository, UserRepository userRepository, WsNotifier wsNotifier,
        AuditService auditService) {
        this.noticeRepository = noticeRepository;
        this.noticeTargetRepository = noticeTargetRepository;
        this.noticeReceiptRepository = noticeReceiptRepository;
        this.noticeAttachmentRepository = noticeAttachmentRepository;
        this.noticeOperationLogRepository = noticeOperationLogRepository;
        this.userRepository = userRepository;
        this.wsNotifier = wsNotifier;
        this.auditService = auditService;
    }

    @Transactional
    public NoticeEntity create(NoticeCreateRequest req) {
        NoticeStatus status = normalizeCreateStatus(req.getStatus());
        validateTime(req.getEffectiveStartAt(), req.getEffectiveEndAt());

        NoticeEntity notice = new NoticeEntity();
        notice.setTitle(req.getTitle());
        notice.setContentRich(req.getContentRich());
        notice.setLevel(req.getLevel());
        notice.setNoticeType(req.getNoticeType());
        notice.setStatus(status);
        notice.setPinned(req.getPinned());
        notice.setEffectiveStartAt(req.getEffectiveStartAt());
        notice.setEffectiveEndAt(req.getEffectiveEndAt());
        notice.setPublisherId(req.getPublisherId());
        notice = noticeRepository.save(notice);

        saveTargets(notice.getId(), req.getTargets());
        logOperation(notice.getId(), req.getPublisherId(), status == NoticeStatus.DRAFT ? "CREATE_DRAFT" : "PUBLISH",
            "created by create api");

        if (status == NoticeStatus.PUBLISHED && req.getLevel() == NoticeLevel.URGENT) {
            wsNotifier.push("/topic/notice.urgent.published", Map.of("noticeId", notice.getId(), "title", notice.getTitle()));
        }
        log.info("notice created, id={} status={}", notice.getId(), notice.getStatus());
        return notice;
    }

    public List<NoticeEntity> listPublished() {
        return noticeRepository.findByStatusOrderByPinnedDescCreatedAtDesc(NoticeStatus.PUBLISHED);
    }

    public List<NoticeEntity> listPublished(Long userId) {
        List<NoticeEntity> published = listPublished();
        if (userId == null) {
            return published;
        }
        UserEntity user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return List.of();
        }
        Set<String> ownerBuildings = parseTokens(user.getBuildings());
        List<Long> noticeIds = published.stream().map(NoticeEntity::getId).toList();
        Map<Long, List<NoticeTargetEntity>> targetMap = noticeTargetRepository.findByNoticeIdIn(noticeIds)
            .stream()
            .collect(java.util.stream.Collectors.groupingBy(NoticeTargetEntity::getNoticeId));
        return published.stream()
            .filter(notice -> matchNoticeTargets(targetMap.getOrDefault(notice.getId(), List.of()), ownerBuildings))
            .toList();
    }

    public List<NoticeEntity> listAdminHistory(String status, String level, String keyword) {
        NoticeStatus statusEnum = parseStatus(status);
        NoticeLevel levelEnum = parseLevel(level);
        String keywordLike = isBlank(keyword) ? null : "%" + keyword.trim().toLowerCase() + "%";

        Specification<NoticeEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (statusEnum != null) {
                predicates.add(cb.equal(root.get("status"), statusEnum));
            }
            if (levelEnum != null) {
                predicates.add(cb.equal(root.get("level"), levelEnum));
            }
            if (keywordLike != null) {
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("title")), keywordLike),
                    cb.like(cb.lower(root.get("contentRich")), keywordLike)));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
        return noticeRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    public Map<String, Object> adminDetail(Long noticeId) {
        NoticeEntity notice = requireNotice(noticeId);
        Map<String, Object> data = new HashMap<>();
        data.put("notice", notice);
        data.put("targets", noticeTargetRepository.findByNoticeId(noticeId));
        data.put("attachments", noticeAttachmentRepository.findByNoticeIdOrderBySortNoAscCreatedAtAsc(noticeId));
        data.put("operationLogs", noticeOperationLogRepository.findByNoticeIdOrderByCreatedAtDesc(noticeId).stream()
            .map(logEntity -> {
                UserEntity operator = logEntity.getOperatorId() == null
                    ? null
                    : userRepository.findById(logEntity.getOperatorId()).orElse(null);
                String operatorName;
                if (operator != null && !isBlank(operator.getName())) {
                    operatorName = operator.getName();
                } else if (logEntity.getOperatorId() != null && logEntity.getOperatorId() == 0L) {
                    operatorName = "系统";
                } else {
                    operatorName = "管理员";
                }
                Map<String, Object> row = new HashMap<>();
                row.put("id", logEntity.getId());
                row.put("operatorId", logEntity.getOperatorId());
                row.put("operatorName", operatorName);
                row.put("actionType", logEntity.getActionType());
                row.put("detailText", logEntity.getDetailText());
                row.put("createdAt", logEntity.getCreatedAt());
                return row;
            })
            .toList());
        return data;
    }

    public List<NoticeOperationLogEntity> listOperationLogs(Long noticeId) {
        requireNotice(noticeId);
        return noticeOperationLogRepository.findByNoticeIdOrderByCreatedAtDesc(noticeId);
    }

    public Map<String, Object> readers(Long noticeId, int page, int size, String receiptType, String keyword) {
        requireNotice(noticeId);
        NoticeReceiptType type = parseReceiptType(receiptType);
        String normalizedKeyword = isBlank(keyword) ? null : keyword.trim().toLowerCase();
        List<NoticeReceiptEntity> allReceipts = noticeReceiptRepository.findByNoticeId(noticeId).stream()
            .filter(receipt -> type == null || receipt.getReceiptType() == type)
            .sorted(Comparator.comparing(NoticeReceiptEntity::getCreatedAt).reversed())
            .toList();

        List<Map<String, Object>> filteredItems = allReceipts.stream()
            .map(receipt -> {
                UserEntity user = userRepository.findById(receipt.getUserId()).orElse(null);
                if (normalizedKeyword != null && !matchKeyword(user, normalizedKeyword)) {
                    return null;
                }
                Map<String, Object> item = new HashMap<>();
                item.put("userId", receipt.getUserId());
                item.put("userName", user == null ? "" : user.getName());
                item.put("mobile", user == null ? "" : maskMobile(user.getMobile()));
                item.put("receiptType", receipt.getReceiptType());
                item.put("ackAt", receipt.getAckAt());
                item.put("createdAt", receipt.getCreatedAt());
                return item;
            })
            .filter(item -> item != null)
            .toList();

        int fromIndex = Math.max(0, page * size);
        int toIndex = Math.min(filteredItems.size(), fromIndex + size);
        List<Map<String, Object>> items = fromIndex >= filteredItems.size()
            ? List.of()
            : filteredItems.subList(fromIndex, toIndex);

        Map<String, Object> payload = new HashMap<>();
        payload.put("page", page);
        payload.put("size", size);
        payload.put("total", filteredItems.size());
        payload.put("items", items);
        return payload;
    }

    @Transactional
    public NoticeReceiptEntity confirm(Long noticeId, Long userId, String userAgent, String clientIp) {
        return writeReceipt(noticeId, userId, NoticeReceiptType.ACK, userAgent, clientIp);
    }

    @Transactional
    public Map<String, Object> addAttachment(Long noticeId, MultipartFile file, Long uploadedBy) {
        requireNotice(noticeId);
        if (file == null || file.isEmpty()) {
            throw new BizException("NOTICE_ATTACHMENT_EMPTY", "file cannot be empty");
        }

        String originalName = file.getOriginalFilename() == null ? "unknown" : file.getOriginalFilename();
        String fileExt = "";
        int dotIdx = originalName.lastIndexOf('.');
        if (dotIdx >= 0 && dotIdx < originalName.length() - 1) {
            fileExt = originalName.substring(dotIdx);
        }
        String savedName = UUID.randomUUID().toString().replace("-", "") + fileExt;
        Path uploadDir = Paths.get(System.getProperty("user.dir"), "uploads", "notices");
        try {
            Files.createDirectories(uploadDir);
            Files.copy(file.getInputStream(), uploadDir.resolve(savedName), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new BizException("NOTICE_ATTACHMENT_SAVE_FAILED", "save attachment failed");
        }

        List<NoticeAttachmentEntity> existing = noticeAttachmentRepository.findByNoticeIdOrderBySortNoAscCreatedAtAsc(noticeId);
        int nextSort = existing.stream().map(NoticeAttachmentEntity::getSortNo).max(Comparator.naturalOrder()).orElse(0) + 1;

        NoticeAttachmentEntity entity = new NoticeAttachmentEntity();
        entity.setNoticeId(noticeId);
        entity.setMediaType(resolveMediaType(file.getContentType()));
        entity.setFileName(originalName);
        entity.setFileUrl("/uploads/notices/" + savedName);
        entity.setFileSize(file.getSize());
        entity.setSortNo(nextSort);
        entity.setUploadedBy(uploadedBy == null ? 0L : uploadedBy);
        entity = noticeAttachmentRepository.save(entity);

        Map<String, Object> payload = new HashMap<>();
        payload.put("id", entity.getId());
        payload.put("url", entity.getFileUrl());
        payload.put("mediaType", entity.getMediaType());
        payload.put("size", entity.getFileSize());
        payload.put("name", entity.getFileName());
        logOperation(noticeId, uploadedBy, "ATTACHMENT_ADD", "attachment added: " + entity.getFileName());
        return payload;
    }

    @Transactional
    public NoticeEntity revoke(Long noticeId, Long operatorId) {
        NoticeEntity notice = requireNotice(noticeId);
        if (notice.getStatus() != NoticeStatus.PUBLISHED) {
            throw new BizException("NOTICE_CANNOT_REVOKE", "only published notice can be revoked");
        }
        notice.setStatus(NoticeStatus.REVOKED);
        notice = noticeRepository.save(notice);
        logOperation(noticeId, operatorId, "REVOKE", "status from PUBLISHED to REVOKED");
        log.info("notice revoked, id={} operator={}", noticeId, operatorId);
        return notice;
    }

    @Transactional
    public NoticeEntity publishDraft(Long noticeId, Long operatorId) {
        NoticeEntity notice = requireNotice(noticeId);
        if (notice.getStatus() != NoticeStatus.DRAFT) {
            throw new BizException("NOTICE_CANNOT_PUBLISH", "only draft notice can be published");
        }
        validateTime(notice.getEffectiveStartAt(), notice.getEffectiveEndAt());
        notice.setStatus(NoticeStatus.PUBLISHED);
        notice = noticeRepository.save(notice);
        logOperation(noticeId, operatorId, "PUBLISH_DRAFT", "status from DRAFT to PUBLISHED");
        pushUrgentNotice(notice);
        return notice;
    }

    @Transactional
    public NoticeEntity republish(Long noticeId, NoticeRepublishRequest request) {
        NoticeEntity notice = requireNotice(noticeId);
        if (notice.getStatus() != NoticeStatus.REVOKED && notice.getStatus() != NoticeStatus.EXPIRED) {
            throw new BizException("NOTICE_CANNOT_REPUBLISH", "only revoked/expired notice can be republished");
        }
        validateTime(request.getEffectiveStartAt(), request.getEffectiveEndAt());
        notice.setEffectiveStartAt(request.getEffectiveStartAt());
        notice.setEffectiveEndAt(request.getEffectiveEndAt());
        notice.setStatus(NoticeStatus.PUBLISHED);
        notice = noticeRepository.save(notice);
        logOperation(noticeId, request.getOperatorId(), "REPUBLISH", "status to PUBLISHED and time updated");
        pushUrgentNotice(notice);
        return notice;
    }

    @Transactional
    public NoticeEntity cloneAsNew(Long noticeId, NoticeCloneRequest request) {
        NoticeEntity source = requireNotice(noticeId);
        NoticeStatus targetStatus = normalizeCreateStatus(request.getStatus() == null ? NoticeStatus.DRAFT : request.getStatus());

        Instant effectiveStartAt = request.getEffectiveStartAt() == null ? source.getEffectiveStartAt() : request.getEffectiveStartAt();
        Instant effectiveEndAt = request.getEffectiveEndAt() == null ? source.getEffectiveEndAt() : request.getEffectiveEndAt();
        validateTime(effectiveStartAt, effectiveEndAt);

        NoticeEntity copied = new NoticeEntity();
        copied.setTitle(source.getTitle());
        copied.setContentRich(source.getContentRich());
        copied.setLevel(source.getLevel());
        copied.setNoticeType(source.getNoticeType());
        copied.setStatus(targetStatus);
        copied.setPinned(source.getPinned());
        copied.setEffectiveStartAt(effectiveStartAt);
        copied.setEffectiveEndAt(effectiveEndAt);
        copied.setPublisherId(request.getPublisherId());
        copied = noticeRepository.save(copied);

        List<NoticeCreateRequest.TargetItem> items = noticeTargetRepository.findByNoticeId(noticeId).stream()
            .map(entity -> {
                NoticeCreateRequest.TargetItem item = new NoticeCreateRequest.TargetItem();
                item.setTargetType(entity.getTargetType());
                item.setTargetValue(entity.getTargetValue());
                return item;
            }).toList();
        saveTargets(copied.getId(), items);

        logOperation(noticeId, request.getOperatorId(), "CLONE_SOURCE", "cloned to noticeId=" + copied.getId());
        logOperation(copied.getId(), request.getOperatorId(),
            targetStatus == NoticeStatus.DRAFT ? "CLONE_DRAFT" : "CLONE_PUBLISHED",
            "sourceNoticeId=" + noticeId);
        if (targetStatus == NoticeStatus.PUBLISHED) {
            pushUrgentNotice(copied);
        }
        return copied;
    }

    @Transactional
    public void delete(Long noticeId, Long operatorId) {
        NoticeEntity notice = requireNotice(noticeId);
        logOperation(noticeId, operatorId, "DELETE", "notice deleted");
        noticeAttachmentRepository.deleteByNoticeId(noticeId);
        noticeReceiptRepository.deleteByNoticeId(noticeId);
        noticeTargetRepository.deleteByNoticeId(noticeId);
        noticeRepository.delete(notice);
        log.info("notice deleted, id={} operator={}", noticeId, operatorId);
    }

    @Transactional
    public NoticeReceiptEntity writeReceipt(Long noticeId, Long userId, NoticeReceiptType receiptType, String userAgent,
        String clientIp) {
        requireNotice(noticeId);
        return noticeReceiptRepository.findByNoticeIdAndUserIdAndReceiptType(noticeId, userId, receiptType)
            .orElseGet(() -> {
                NoticeReceiptEntity receipt = new NoticeReceiptEntity();
                receipt.setNoticeId(noticeId);
                receipt.setUserId(userId);
                receipt.setReceiptType(receiptType);
                receipt.setAckAt(Instant.now());
                receipt.setUserAgent(userAgent);
                receipt.setClientIp(clientIp);
                return noticeReceiptRepository.save(receipt);
            });
    }

    public Map<String, Object> stats(Long noticeId) {
        long readCount = noticeReceiptRepository.countByNoticeIdAndReceiptType(noticeId, NoticeReceiptType.READ);
        long ackCount = noticeReceiptRepository.countByNoticeIdAndReceiptType(noticeId, NoticeReceiptType.ACK);
        Map<String, Object> map = new HashMap<>();
        map.put("readCount", readCount);
        map.put("ackCount", ackCount);
        map.put("receipts", noticeReceiptRepository.findByNoticeId(noticeId));
        return map;
    }

    @Transactional
    @Scheduled(cron = "0 */5 * * * ?")
    public void expireNoticesJob() {
        List<NoticeEntity> expired = noticeRepository.findByStatusAndEffectiveEndAtBefore(NoticeStatus.PUBLISHED,
            Instant.now());
        expired.forEach(n -> n.setStatus(NoticeStatus.EXPIRED));
        noticeRepository.saveAll(expired);
        if (!expired.isEmpty()) {
            log.info("expired notices count={}", expired.size());
        }
    }

    @Transactional
    @Scheduled(cron = "0 * * * * ?")
    public void publishScheduledDraftsJob() {
        Instant now = Instant.now();
        List<NoticeEntity> dueDrafts = noticeRepository.findByStatusAndEffectiveStartAtBeforeAndEffectiveEndAtAfter(
            NoticeStatus.DRAFT, now, now);
        if (dueDrafts.isEmpty()) {
            return;
        }
        for (NoticeEntity notice : dueDrafts) {
            notice.setStatus(NoticeStatus.PUBLISHED);
            pushUrgentNotice(notice);
            logOperation(notice.getId(), 0L, "AUTO_PUBLISH", "scheduled publish");
        }
        noticeRepository.saveAll(dueDrafts);
        log.info("scheduled notices published count={}", dueDrafts.size());
    }

    private NoticeEntity requireNotice(Long noticeId) {
        return noticeRepository.findById(noticeId)
            .orElseThrow(() -> new BizException("NOTICE_NOT_FOUND", "notice not found"));
    }

    private NoticeStatus normalizeCreateStatus(NoticeStatus status) {
        if (status == null) {
            return NoticeStatus.PUBLISHED;
        }
        if (status != NoticeStatus.DRAFT && status != NoticeStatus.PUBLISHED) {
            throw new BizException("INVALID_NOTICE_STATUS", "status must be DRAFT/PUBLISHED");
        }
        return status;
    }

    private NoticeStatus parseStatus(String status) {
        if (isBlank(status)) {
            return null;
        }
        try {
            return NoticeStatus.valueOf(status.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BizException("INVALID_NOTICE_STATUS", "unknown status");
        }
    }

    private NoticeLevel parseLevel(String level) {
        if (isBlank(level)) {
            return null;
        }
        try {
            return NoticeLevel.valueOf(level.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BizException("INVALID_NOTICE_LEVEL", "unknown notice level");
        }
    }

    private NoticeReceiptType parseReceiptType(String receiptType) {
        if (isBlank(receiptType)) {
            return null;
        }
        try {
            return NoticeReceiptType.valueOf(receiptType.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BizException("INVALID_RECEIPT_TYPE", "receiptType must be READ/ACK");
        }
    }

    private void saveTargets(Long noticeId, List<NoticeCreateRequest.TargetItem> targets) {
        targets.forEach(item -> {
            NoticeTargetEntity target = new NoticeTargetEntity();
            target.setNoticeId(noticeId);
            target.setTargetType(item.getTargetType());
            target.setTargetValue(item.getTargetValue());
            noticeTargetRepository.save(target);
        });
    }

    private void validateTime(Instant startAt, Instant endAt) {
        if (startAt == null || endAt == null || !endAt.isAfter(startAt)) {
            throw new BizException("INVALID_NOTICE_TIME", "effectiveEndAt must be later than effectiveStartAt");
        }
    }

    private void pushUrgentNotice(NoticeEntity notice) {
        if (notice.getStatus() == NoticeStatus.PUBLISHED && notice.getLevel() == NoticeLevel.URGENT) {
            wsNotifier.push("/topic/notice.urgent.published", Map.of("noticeId", notice.getId(), "title", notice.getTitle()));
        }
    }

    private void logOperation(Long noticeId, Long operatorId, String action, String detail) {
        NoticeOperationLogEntity logEntity = new NoticeOperationLogEntity();
        logEntity.setNoticeId(noticeId);
        logEntity.setOperatorId(operatorId == null ? 0L : operatorId);
        logEntity.setActionType(action);
        logEntity.setDetailText(detail);
        noticeOperationLogRepository.save(logEntity);

        AuditWriteRequest audit = new AuditWriteRequest();
        audit.setModule("NOTICE");
        audit.setEventType(action);
        audit.setAction(action);
        audit.setActorId(operatorId);
        audit.setTargetType("NOTICE");
        audit.setTargetId(noticeId);
        audit.setTargetName("NOTICE-" + noticeId);
        audit.setExtraJson("{\"impactCount\":1}");
        auditService.record(audit);
    }

    private boolean matchKeyword(UserEntity user, String keyword) {
        if (user == null) {
            return false;
        }
        return (user.getName() != null && user.getName().toLowerCase().contains(keyword))
            || (user.getMobile() != null && user.getMobile().toLowerCase().contains(keyword));
    }

    private String resolveMediaType(String contentType) {
        if (contentType == null) {
            return "FILE";
        }
        if (contentType.startsWith("image/")) {
            return "IMAGE";
        }
        if (contentType.startsWith("video/")) {
            return "VIDEO";
        }
        return "FILE";
    }

    private String maskMobile(String mobile) {
        if (isBlank(mobile) || mobile.length() < 7) {
            return mobile == null ? "" : mobile;
        }
        return mobile.substring(0, 3) + "****" + mobile.substring(mobile.length() - 4);
    }

    private boolean matchNoticeTargets(List<NoticeTargetEntity> targets, Set<String> ownerBuildings) {
        if (targets == null || targets.isEmpty()) {
            return true;
        }
        for (NoticeTargetEntity target : targets) {
            String type = target.getTargetType() == null ? "" : target.getTargetType().trim().toUpperCase();
            if ("ALL".equals(type)) {
                return true;
            }
            if ("BUILDING".equals(type)) {
                Set<String> values = parseTokens(target.getTargetValue());
                for (String value : values) {
                    if (ownerBuildings.contains(value)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private Set<String> parseTokens(String text) {
        if (isBlank(text)) {
            return Set.of();
        }
        Set<String> result = new HashSet<>();
        Arrays.stream(text.split("[,，;；\\s]+"))
            .map(String::trim)
            .filter(token -> !token.isEmpty())
            .forEach(result::add);
        return result;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
