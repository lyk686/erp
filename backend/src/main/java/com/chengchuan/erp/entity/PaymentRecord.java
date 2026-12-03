package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** payment_record 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("payment_record")
public class PaymentRecord {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long settlementId;
    private BigDecimal amount;
    private String method;
    private String referenceNo;
    private String notes;
    private String actor;
    private LocalDateTime createdAt;
}
