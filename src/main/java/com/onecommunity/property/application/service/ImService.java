package com.onecommunity.property.application.service;

import com.onecommunity.property.common.BizException;
import com.onecommunity.property.domain.entity.ImMessageEntity;
import com.onecommunity.property.domain.entity.ImMessageReadEntity;
import com.onecommunity.property.domain.entity.ImSessionEntity;
import com.onecommunity.property.domain.entity.WorkOrderEntity;
import com.onecommunity.property.domain.model.ImSessionStatus;
import com.onecommunity.property.domain.model.ImMessageType;
import com.onecommunity.property.domain.model.WorkOrderStatus;
import com.onecommunity.property.infrastructure.push.WsNotifier;
import com.onecommunity.property.repository.ImMessageRepository;
import com.onecommunity.property.repository.ImMessageReadRepository;
import com.onecommunity.property.repository.ImSessionRepository;
import com.onecommunity.property.repository.WorkOrderRepository;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ImService {

    private final ImSessionRepository imSessionRepository;
    private final ImMessageRepository imMessageRepository;
    private final ImMessageReadRepository imMessageReadRepository;
    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderAttachmentService workOrderAttachmentService;
    private final SensitiveWordFilterService sensitiveWordFilterService;
    private final WsNotifier wsNotifier;
    private static final Pattern ATTACHMENT_ID_PATTERN = Pattern.compile("/attachments/(\\d+)/content", Pattern.CASE_INSENSITIVE);

    public ImService(ImSessionRepository imSessionRepository, ImMessageRepository imMessageRepository,
        ImMessageReadRepository imMessageReadRepository, WorkOrderRepository workOrderRepository,
        WorkOrderAttachmentService workOrderAttachmentService,
        SensitiveWordFilterService sensitiveWordFilterService, WsNotifier wsNotifier) {
        this.imSessionRepository = imSessionRepository;
        this.imMessageRepository = imMessageRepository;
        this.imMessageReadRepository = imMessageReadRepository;
        this.workOrderRepository = workOrderRepository;
        this.workOrderAttachmentService = workOrderAttachmentService;
        this.sensitiveWordFilterService = sensitiveWordFilterService;
        this.wsNotifier = wsNotifier;
    }

    @Transactional
    public ImSessionEntity getOrCreateByWorkOrder(Long workOrderId) {
        WorkOrderEntity workOrder = workOrderRepository.findById(workOrderId)
            .orElseThrow(() -> new BizException("WORK_ORDER_NOT_FOUND", "work order not found"));
        return imSessionRepository.findByWorkOrderId(workOrderId).orElseGet(() -> {
            ImSessionEntity entity = new ImSessionEntity();
            entity.setWorkOrderId(workOrder.getId());
            entity.setStatus(ImSessionStatus.ACTIVE);
            return imSessionRepository.save(entity);
        });
    }

    public List<ImMessageEntity> listMessages(Long sessionId) {
        requireSession(sessionId);
        return imMessageRepository.findBySessionIdOrderByCreatedAtAsc(sessionId);
    }

    public ImSessionEntity findByWorkOrder(Long workOrderId) {
        return imSessionRepository.findByWorkOrderId(workOrderId)
            .orElseThrow(() -> new BizException("SESSION_NOT_FOUND", "session not found"));
    }

    public Map<String, Object> unreadCount(Long sessionId, Long userId) {
        requireSession(sessionId);
        long count = imMessageReadRepository.countUnreadBySessionIdAndUserId(sessionId, userId);
        return Map.of("sessionId", sessionId, "userId", userId, "unreadCount", count);
    }

    @Transactional
    public Map<String, Object> markRead(Long sessionId, Long userId) {
        requireSession(sessionId);
        List<Long> unreadMessageIds = imMessageReadRepository.findUnreadMessageIds(sessionId, userId);
        Instant now = Instant.now();
        for (Long messageId : unreadMessageIds) {
            ImMessageReadEntity readEntity = new ImMessageReadEntity();
            readEntity.setSessionId(sessionId);
            readEntity.setMessageId(messageId);
            readEntity.setUserId(userId);
            readEntity.setReadAt(now);
            imMessageReadRepository.save(readEntity);
        }
        wsNotifier.push("/topic/im.message.read", Map.of("sessionId", sessionId, "userId", userId, "readCount", unreadMessageIds.size()));
        return Map.of("sessionId", sessionId, "userId", userId, "readCount", unreadMessageIds.size());
    }

    public List<Map<String, Object>> notifications(Long userId) {
        return imSessionRepository.findAll().stream()
            .map(session -> {
                long count = imMessageReadRepository.countUnreadBySessionIdAndUserId(session.getId(), userId);
                if (count <= 0) {
                    return null;
                }
                Map<String, Object> item = new HashMap<>();
                item.put("sessionId", session.getId());
                item.put("workOrderId", session.getWorkOrderId());
                item.put("unreadCount", count);
                item.put("sessionStatus", session.getStatus());
                return item;
            })
            .filter(item -> item != null)
            .toList();
    }

    @Transactional
    public ImMessageEntity send(Long sessionId, ImMessageEntity message) {
        ImSessionEntity session = requireSession(sessionId);
        if (session.getStatus() == ImSessionStatus.READ_ONLY) {
            throw new BizException("SESSION_READ_ONLY", "session is read only");
        }
        WorkOrderEntity workOrder = workOrderRepository.findById(session.getWorkOrderId())
            .orElseThrow(() -> new BizException("WORK_ORDER_NOT_FOUND", "work order not found"));
        if (workOrder.getStatus() == WorkOrderStatus.COMPLETED || workOrder.getStatus() == WorkOrderStatus.CLOSED) {
            throw new BizException("SESSION_READ_ONLY", "completed/closed work order cannot send message");
        }
        if (message.getMsgType() == ImMessageType.IMAGE) {
            List<Long> attachmentIds = extractAttachmentIds(message.getContent());
            if (!attachmentIds.isEmpty()) {
                workOrderAttachmentService.bindToWorkOrder(workOrder.getId(), null, attachmentIds);
            }
        }
        message.setSessionId(sessionId);
        message.setBlocked(false);
        ImMessageEntity saved = imMessageRepository.save(message);

        SensitiveWordFilterService.FilterResult result = sensitiveWordFilterService.filter(saved.getContent(),
            saved.getId());
        saved.setFilteredContent(result.getFilteredContent());
        saved.setBlocked(result.isBlocked());
        saved = imMessageRepository.save(saved);

        if (saved.getBlocked()) {
            throw new BizException("MESSAGE_BLOCKED", "message contains high-risk sensitive words");
        }
        wsNotifier.push("/topic/im.message.new", Map.of("sessionId", sessionId, "messageId", saved.getId()));
        return saved;
    }

    @Transactional
    public void markReadOnlyByWorkOrder(Long workOrderId) {
        imSessionRepository.findByWorkOrderId(workOrderId).ifPresent(session -> {
            session.setStatus(ImSessionStatus.READ_ONLY);
            imSessionRepository.save(session);
        });
    }

    private ImSessionEntity requireSession(Long sessionId) {
        return imSessionRepository.findById(sessionId)
            .orElseThrow(() -> new BizException("SESSION_NOT_FOUND", "session not found"));
    }

    private List<Long> extractAttachmentIds(String content) {
        if (content == null || content.isBlank()) {
            return List.of();
        }
        Matcher matcher = ATTACHMENT_ID_PATTERN.matcher(content);
        List<Long> ids = new java.util.ArrayList<>();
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
