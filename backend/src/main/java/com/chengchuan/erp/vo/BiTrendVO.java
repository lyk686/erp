package com.chengchuan.erp.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
public class BiTrendVO extends BiMetricsVO {
    private LocalDate period, from, to;
}
