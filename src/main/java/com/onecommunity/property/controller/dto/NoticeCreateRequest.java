package com.onecommunity.property.controller.dto;

import com.onecommunity.property.domain.model.NoticeLevel;
import com.onecommunity.property.domain.model.NoticeStatus;
import com.onecommunity.property.domain.model.NoticeType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import lombok.Data;

@Data
public class NoticeCreateRequest {

    @NotBlank
    private String title;

    @NotBlank
    private String contentRich;

    @NotNull
    private NoticeLevel level;

    @NotNull
    private NoticeType noticeType;

    @NotNull
    private Boolean pinned;

    @NotNull
    private Instant effectiveStartAt;

    @NotNull
    private Instant effectiveEndAt;

    @NotNull
    private Long publisherId;

    private NoticeStatus status;

    @NotEmpty
    private List<TargetItem> targets;

    @Data
    public static class TargetItem {
        @NotBlank
        private String targetType;

        @NotBlank
        private String targetValue;
    }
}
