package com.onecommunity.property.controller.dto;

import com.onecommunity.property.domain.model.NoticeReceiptType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class NoticeReceiptRequest {

    @NotNull
    private Long userId;

    @NotNull
    private NoticeReceiptType receiptType;
}
