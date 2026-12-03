package com.chengchuan.erp.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ReportVO {
    private BigDecimal grossSales, salesReturns, netSales, purchases, purchaseReturns;
    private List<ProductSalesVO> topProducts;
    private List<StatusCountVO> orderStatus;
    private InventoryTotalsVO inventoryTotals;
    private String from, to;
}
