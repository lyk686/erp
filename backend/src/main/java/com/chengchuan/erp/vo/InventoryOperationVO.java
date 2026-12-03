package com.chengchuan.erp.vo;

import com.chengchuan.erp.entity.*;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class InventoryOperationVO extends InventoryOperation {
    private String sku;
    private String productName;
    private String warehouseName;
    private String targetWarehouseName;
}
