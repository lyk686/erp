package com.chengchuan.erp.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class BiRankingVO extends BiMetricsVO {
    private long id;
    private String name, code;
}
