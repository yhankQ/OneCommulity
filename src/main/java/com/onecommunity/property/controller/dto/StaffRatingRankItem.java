package com.onecommunity.property.controller.dto;

import lombok.Data;

@Data
public class StaffRatingRankItem {

    private Long staffId;
    private String staffName;
    private String department;
    private Long evaluationCount;
    private Long positiveCount;
    private Double positiveRate;
    private Double averageStar;
    private Double weightedScore;
    private Integer rank;
}
