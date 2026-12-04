package com.chengchuan.erp.vo;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class BiDetailVO {
    private String eventType, sourceNo, orderNo, shopName, warehouseName, sku, productName;
    private long sourceId, orderId, productId, shippedQty, returnedQty;
    private LocalDateTime eventTime;
    private BigDecimal price, grossSales, salesReturns, netSales;
}
