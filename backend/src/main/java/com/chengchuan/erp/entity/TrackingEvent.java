package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/** tracking_event 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("tracking_event")
public class TrackingEvent {
    @TableId(type = IdType.AUTO)
    private Long id;

    private Long shipmentId;
    private String status;
    private String description;
    private LocalDateTime createdAt;
}
