package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;

/** purchase_line 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("purchase_line")
public class PurchaseLine {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long purchaseId;
    private Long productId;
    private String sku;
    private String productName;
    private Integer qty;
    private Integer received;
    private Integer returned;
    private BigDecimal price;
}
