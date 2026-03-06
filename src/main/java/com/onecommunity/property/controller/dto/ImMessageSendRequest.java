package com.onecommunity.property.controller.dto;

import com.onecommunity.property.domain.model.ImMessageType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ImMessageSendRequest {

    @NotNull
    private Long senderId;

    @NotNull
    private ImMessageType msgType;

    @NotBlank
    private String content;
}
