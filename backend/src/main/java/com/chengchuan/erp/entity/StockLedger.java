package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/** stock_ledger 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("stock_ledger")
public class StockLedger {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long warehouseId;
    private Long productId;
    private String action;
    private String sourceNo;
    private Integer beforeHand;
    private Integer afterHand;
    private Integer beforeReserved;
    private Integer afterReserved;
    private String reason;
    private String actor;
    private LocalDateTime createdAt;
}
