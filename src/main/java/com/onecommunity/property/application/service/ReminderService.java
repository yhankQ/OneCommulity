package com.onecommunity.property.application.service;

import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.domain.entity.MessageReminderEntity;
import com.onecommunity.property.infrastructure.push.WsNotifier;
import com.onecommunity.property.repository.MessageReminderRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReminderService {

    private final MessageReminderRepository messageReminderRepository;
    private final WsNotifier wsNotifier;

    public ReminderService(MessageReminderRepository messageReminderRepository, WsNotifier wsNotifier) {
        this.messageReminderRepository = messageReminderRepository;
        this.wsNotifier = wsNotifier;
    }

    @Transactional
    public MessageReminderEntity create(Long userId, String remindType, String title, String contentText, String refType, Long refId) {
        MessageReminderEntity entity = new MessageReminderEntity();
        entity.setUserId(userId);
        entity.setRemindType(remindType);
        entity.setTitle(title);
        entity.setContentText(contentText);
        entity.setRefType(refType);
        entity.setRefId(refId);
        MessageReminderEntity saved = messageReminderRepository.save(entity);
        wsNotifier.push("/topic/reminder.new", Map.of("userId", userId, "reminderId", saved.getId()));
        return saved;
    }

    @Transactional
    public int createBatch(List<Long> userIds, String remindType, String title, String contentText, String refType, Long refId) {
        if (userIds == null || userIds.isEmpty()) {
            return 0;
        }
        int created = 0;
        for (Long userId : userIds.stream().distinct().toList()) {
            if (userId == null || userId <= 0) {
                continue;
            }
            create(userId, remindType, title, contentText, refType, refId);
            created++;
        }
        return created;
    }

    public PagedResponse<MessageReminderEntity> list(Long userId, Boolean unreadOnly, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200), Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = Boolean.TRUE.equals(unreadOnly)
            ? messageReminderRepository.findByUserIdAndReadFlagOrderByCreatedAtDesc(userId, false, pageable)
            : messageReminderRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        return new PagedResponse<>(
            result.getContent(),
            result.getNumber(),
            result.getSize(),
            result.getTotalElements(),
            result.getTotalPages(),
            result.isFirst(),
            result.isLast()
        );
    }

    public long unreadCount(Long userId) {
        return messageReminderRepository.countByUserIdAndReadFlag(userId, false);
    }

    public boolean existsRecent(Long userId, String remindType, String refType, Long refId, Instant createdAfter) {
        return messageReminderRepository.existsByUserIdAndRemindTypeAndRefTypeAndRefIdAndCreatedAtAfter(
            userId, remindType, refType, refId, createdAfter);
    }

    @Transactional
    public int markRead(Long userId, List<Long> reminderIds) {
        List<MessageReminderEntity> rows;
        if (reminderIds == null || reminderIds.isEmpty()) {
            var allUnread = messageReminderRepository.findByUserIdAndReadFlagOrderByCreatedAtDesc(
                userId, false, PageRequest.of(0, 200, Sort.by(Sort.Direction.DESC, "createdAt")));
            rows = new ArrayList<>(allUnread.getContent());
        } else {
            rows = messageReminderRepository.findByIdInAndUserId(reminderIds, userId);
        }
        int count = 0;
        for (MessageReminderEntity row : rows) {
            if (!row.isReadFlag()) {
                row.setReadFlag(true);
                row.setReadAt(Instant.now());
                row.setUpdatedAt(Instant.now());
                messageReminderRepository.save(row);
                count++;
            }
        }
        wsNotifier.push("/topic/reminder.read", Map.of("userId", userId, "readCount", count));
        return count;
    }

    @Scheduled(cron = "0 20 3 * * ?")
    @Transactional
    public void cleanupExpiredReminders() {
        Instant deadline = Instant.now().minus(Duration.ofDays(60));
        messageReminderRepository.deleteByCreatedAtBefore(deadline);
    }
}
