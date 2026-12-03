package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;

/** after_sale_line 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("after_sale_line")
public class AfterSaleLine {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long returnId;
    private Long salesLineId;
    private Long productId;
    private String sku;
    private String productName;
    private Integer qty;
    private Integer goodQty;
    private Integer damagedQty;
    private BigDecimal price;
}
