package com.onecommunity.property.controller.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LeaveReviewRequest {
    private String status;
    private Long reviewerId;
    private String note;
}
