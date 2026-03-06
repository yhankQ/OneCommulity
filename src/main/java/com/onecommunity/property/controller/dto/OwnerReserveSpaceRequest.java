package com.onecommunity.property.controller.dto;

import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OwnerReserveSpaceRequest {
    private Long ownerId;
    private Long vehicleId;
    private String plateNo;
    private Long spaceId;
    private Instant reserveStartAt;
    private Instant reserveEndAt;
    private String noteText;
}
