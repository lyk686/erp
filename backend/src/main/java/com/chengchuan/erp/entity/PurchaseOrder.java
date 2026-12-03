package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** purchase_order 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("purchase_order")
public class PurchaseOrder {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String docNo;
    private Long supplierId;
    private Long warehouseId;
    private String status;
    private BigDecimal total;
    private String expectedDate;
    private String notes;
    private LocalDateTime createdAt;
}
