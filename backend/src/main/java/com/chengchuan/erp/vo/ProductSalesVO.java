package com.chengchuan.erp.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductSalesVO {
    private String sku, productName;
    private Long qty;
    private BigDecimal amount;
}
