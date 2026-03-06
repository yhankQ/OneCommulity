package com.onecommunity.property.domain.entity;

import com.onecommunity.property.domain.model.ImSessionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "im_session")
public class ImSessionEntity extends BaseEntity {

    @Column(name = "work_order_id", nullable = false, unique = true)
    private Long workOrderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private ImSessionStatus status;
}
