package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import lombok.Data;

@Data
public class NoticeRepublishRequest {

    @NotNull
    private Long operatorId;

    @NotNull
    private Instant effectiveStartAt;

    @NotNull
    private Instant effectiveEndAt;
}
