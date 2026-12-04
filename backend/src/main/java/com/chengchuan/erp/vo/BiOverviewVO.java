package com.chengchuan.erp.vo;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class BiOverviewVO {
    private LocalDate from, to, previousFrom, previousTo;
    private BiMetricsVO current, previous;
    // 单位为百分比；上期为0而本期非0时为null，不制造无穷大增长率。
    private BigDecimal grossSalesChange, salesReturnsChange, netSalesChange, shippedOrdersChange;
}
