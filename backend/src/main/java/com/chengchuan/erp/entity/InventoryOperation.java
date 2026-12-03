package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/** inventory_operation 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("inventory_operation")
public class InventoryOperation {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String docNo;
    private String kind;
    private Long warehouseId;
    private Long targetWarehouseId;
    private Long productId;
    private Integer qty;
    private String reason;
    private String actor;
    private LocalDateTime createdAt;
}
