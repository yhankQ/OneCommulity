package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_parking_reservation")
public class ParkingReservationEntity extends BaseEntity {

    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Column(name = "vehicle_id")
    private Long vehicleId;

    @Column(name = "plate_no", length = 32)
    private String plateNo;

    @Column(name = "space_id")
    private Long spaceId;

    @Column(name = "reserve_start_at", nullable = false)
    private Instant reserveStartAt;

    @Column(name = "reserve_end_at", nullable = false)
    private Instant reserveEndAt;

    @Column(name = "status", nullable = false, length = 16)
    private String status = "PENDING";

    @Column(name = "note_text", length = 255)
    private String noteText;
}
