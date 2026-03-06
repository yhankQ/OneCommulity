package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class NoticePublishRequest {

    @NotNull
    private Long operatorId;
}
