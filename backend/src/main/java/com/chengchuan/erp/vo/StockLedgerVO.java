package com.chengchuan.erp.vo;

import com.chengchuan.erp.entity.*;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class StockLedgerVO extends StockLedger {
    private String sku;
    private String productName;
    private String warehouseName;
    private Integer handDelta;
    private Integer reservedDelta;
}
