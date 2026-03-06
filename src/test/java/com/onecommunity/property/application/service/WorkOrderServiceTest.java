package com.onecommunity.property.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.AssignRequest;
import com.onecommunity.property.controller.dto.WorkOrderCreateRequest;
import com.onecommunity.property.domain.model.WorkOrderCategory;
import com.onecommunity.property.domain.model.WorkOrderStatus;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class WorkOrderServiceTest {

    @Autowired
    private WorkOrderService workOrderService;

    @Test
    void shouldCreatePendingWorkOrder() {
        WorkOrderCreateRequest req = new WorkOrderCreateRequest();
        req.setOwnerId(1L);
        req.setHouseId(1L);
        req.setCategory(WorkOrderCategory.REPAIR);
        req.setContentText("空调外机漏水需要维修");
        req.setLocationText("1栋1单元101");
        req.setImageUrls(List.of("a.jpg"));

        var entity = workOrderService.create(req);
        assertEquals(WorkOrderStatus.PENDING, entity.getStatus());
    }

    @Test
    void shouldRejectAssignWhenNotPending() {
        WorkOrderCreateRequest req = new WorkOrderCreateRequest();
        req.setOwnerId(2L);
        req.setCategory(WorkOrderCategory.COMPLAINT);
        req.setContentText("电梯异响持续存在影响休息");
        req.setLocationText("2栋");
        req.setImageUrls(List.of("a.jpg"));
        var wo = workOrderService.create(req);
        workOrderService.claim(wo.getId(), 10L);

        AssignRequest assignRequest = new AssignRequest();
        assignRequest.setAdminId(11L);
        assignRequest.setStaffId(12L);

        assertThrows(BizException.class, () -> workOrderService.assign(wo.getId(), assignRequest));
    }
}
