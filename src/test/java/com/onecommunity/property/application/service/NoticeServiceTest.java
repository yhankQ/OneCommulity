package com.onecommunity.property.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.onecommunity.property.controller.dto.NoticeCreateRequest;
import com.onecommunity.property.domain.model.NoticeLevel;
import com.onecommunity.property.domain.model.NoticeReceiptType;
import com.onecommunity.property.domain.model.NoticeType;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class NoticeServiceTest {

    @Autowired
    private NoticeService noticeService;

    @Test
    void shouldCreateUrgentAndAck() {
        NoticeCreateRequest req = new NoticeCreateRequest();
        req.setTitle("停电通知");
        req.setContentRich("<p>今晚停电</p>");
        req.setLevel(NoticeLevel.URGENT);
        req.setNoticeType(NoticeType.SAFETY);
        req.setPinned(true);
        req.setPublisherId(1L);
        req.setEffectiveStartAt(Instant.now());
        req.setEffectiveEndAt(Instant.now().plus(1, ChronoUnit.DAYS));

        NoticeCreateRequest.TargetItem target = new NoticeCreateRequest.TargetItem();
        target.setTargetType("ALL");
        target.setTargetValue("ALL");
        req.setTargets(List.of(target));

        var notice = noticeService.create(req);
        noticeService.writeReceipt(notice.getId(), 99L, NoticeReceiptType.ACK, "JUnit", "127.0.0.1");
        var stats = noticeService.stats(notice.getId());
        assertEquals(1L, stats.get("ackCount"));
    }
}
