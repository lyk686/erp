package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

/** inventory 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("inventory")
public class Inventory {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long warehouseId;
    private Long productId;
    private Integer onHand;
    private Integer reserved;
}
