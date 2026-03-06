package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_parking_fee_rule")
public class ParkingFeeRuleEntity extends BaseEntity {

    @Column(name = "rule_name", nullable = false, length = 64)
    private String ruleName;

    @Column(name = "rule_type", nullable = false, length = 16)
    private String ruleType;

    @Column(name = "price_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal priceAmount;

    @Column(name = "unit_text", length = 32)
    private String unitText;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "remark", length = 255)
    private String remark;
}
