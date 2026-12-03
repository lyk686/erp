package com.chengchuan.erp.vo;

import com.chengchuan.erp.entity.*;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class InventoryVO extends Inventory {
    private String sku;
    private String productName;
    private String warehouseName;
    private String unit;
    private Integer safetyStock;
    private Integer available;
}
