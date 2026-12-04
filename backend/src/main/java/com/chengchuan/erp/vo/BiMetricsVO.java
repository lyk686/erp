package com.chengchuan.erp.vo;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class BiMetricsVO {
    private BigDecimal grossSales = BigDecimal.ZERO;
    private BigDecimal salesReturns = BigDecimal.ZERO;
    private BigDecimal netSales = BigDecimal.ZERO;
    private long shippedOrders, shippedQty, returnedQty;
}
