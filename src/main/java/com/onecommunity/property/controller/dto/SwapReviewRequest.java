package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SwapReviewRequest {
    private String status;
    private Long reviewerId;
    private String note;
}
