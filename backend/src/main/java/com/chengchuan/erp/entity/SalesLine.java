package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;

/** sales_line 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("sales_line")
public class SalesLine {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;
    private Long productId;
    private String sku;
    private String productName;
    private Integer qty;
    private BigDecimal price;
}
