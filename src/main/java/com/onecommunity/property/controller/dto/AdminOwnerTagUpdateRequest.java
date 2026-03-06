package com.onecommunity.property.controller.dto;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminOwnerTagUpdateRequest {

    private Boolean blacklisted;
    private Boolean favorite;

    @Size(max = 256)
    private String adminRemark;
}
