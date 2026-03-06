package com.onecommunity.property.controller.dto;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminAssignSpaceRequest {
    private Long ownerId;
    private Long vehicleId;
    private Instant expireAt;
}
