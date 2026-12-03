package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** after_sale 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("after_sale")
public class AfterSale {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String docNo;
    private Long orderId;
    private String status;
    private String reason;
    private BigDecimal amount;
    private LocalDateTime createdAt;
    private LocalDateTime receivedAt;
}
