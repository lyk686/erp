package com.chengchuan.erp.vo;

import com.chengchuan.erp.entity.*;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class SkuMappingVO extends SkuMapping {
    private String shopName;
    private String sku;
    private String productName;
}
