package com.onecommunity.property.controller.dto;

import com.onecommunity.property.domain.model.NoticeStatus;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import lombok.Data;

@Data
public class NoticeCloneRequest {

    @NotNull
    private Long operatorId;

    @NotNull
    private Long publisherId;

    private NoticeStatus status;

    private Instant effectiveStartAt;

    private Instant effectiveEndAt;
}
