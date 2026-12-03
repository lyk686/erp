package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** goods_receipt 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("goods_receipt")
public class GoodsReceipt {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String docNo;
    private Long purchaseId;
    private BigDecimal amount;
    private LocalDateTime createdAt;
}
