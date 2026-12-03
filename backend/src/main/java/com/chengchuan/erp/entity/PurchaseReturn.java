package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** purchase_return 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("purchase_return")
public class PurchaseReturn {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String docNo;
    private Long purchaseId;
    private Long purchaseLineId;
    private Integer qty;
    private BigDecimal amount;
    private String reason;
    private LocalDateTime createdAt;
}
