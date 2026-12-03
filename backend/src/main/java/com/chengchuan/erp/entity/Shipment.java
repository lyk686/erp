package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/** shipment 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("shipment")
public class Shipment {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String docNo;
    private Long orderId;
    private String status;
    private Long channelId;
    private String trackingNo;
    private LocalDateTime createdAt;
}
