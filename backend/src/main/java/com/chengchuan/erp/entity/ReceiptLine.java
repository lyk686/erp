package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

/** receipt_line 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("receipt_line")
public class ReceiptLine {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long receiptId;
    private Long purchaseLineId;
    private Integer qty;
}
