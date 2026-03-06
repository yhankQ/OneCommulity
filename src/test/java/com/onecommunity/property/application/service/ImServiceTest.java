package com.onecommunity.property.application.service;

import static org.junit.jupiter.api.Assertions.assertThrows;

import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.WorkOrderCreateRequest;
import com.onecommunity.property.domain.entity.ImMessageEntity;
import com.onecommunity.property.domain.model.ImMessageType;
import com.onecommunity.property.domain.model.WorkOrderCategory;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class ImServiceTest {

    @Autowired
    private WorkOrderService workOrderService;

    @Autowired
    private ImService imService;

    @Test
    void shouldRejectMessageWhenReadOnly() {
        WorkOrderCreateRequest req = new WorkOrderCreateRequest();
        req.setOwnerId(3L);
        req.setCategory(WorkOrderCategory.SUGGESTION);
        req.setContentText("希望增加儿童游乐区域设施");
        req.setLocationText("3栋");
        req.setImageUrls(List.of("a.jpg"));
        var wo = workOrderService.create(req);
        workOrderService.claim(wo.getId(), 9L);
        workOrderService.complete(wo.getId(), 9L);
        imService.markReadOnlyByWorkOrder(wo.getId());

        var session = imService.getOrCreateByWorkOrder(wo.getId());
        ImMessageEntity message = new ImMessageEntity();
        message.setSenderId(3L);
        message.setMsgType(ImMessageType.TEXT);
        message.setContent("hello");

        assertThrows(BizException.class, () -> imService.send(session.getId(), message));
    }
}
