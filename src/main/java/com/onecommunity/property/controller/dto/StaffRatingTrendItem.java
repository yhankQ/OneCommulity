package com.onecommunity.property.controller.dto;

import java.time.LocalDate;
import lombok.Data;

@Data
public class StaffRatingTrendItem {

    private LocalDate date;
    private Long evaluationCount;
    private Double averageStar;
    private Double positiveRate;
}
