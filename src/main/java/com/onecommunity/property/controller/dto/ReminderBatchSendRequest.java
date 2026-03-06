package com.onecommunity.property.controller.dto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReminderBatchSendRequest {
    private List<Long> userIds;
    private String remindType;
    private String title;
    private String contentText;
    private String refType;
    private Long refId;
}
