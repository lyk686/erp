package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** sales_order 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("sales_order")
public class SalesOrder {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String docNo;
    private Long customerId;
    private Long shopId;
    private Long warehouseId;
    private String externalNo;
    private String address;
    private String status;
    private BigDecimal total;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime shippedAt;
}
