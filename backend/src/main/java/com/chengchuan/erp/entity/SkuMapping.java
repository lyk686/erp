package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

/** sku_mapping 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("sku_mapping")
public class SkuMapping {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long shopId;
    private String externalSku;
    private Long productId;
}
