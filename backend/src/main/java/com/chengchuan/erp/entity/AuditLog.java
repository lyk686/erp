package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/** audit_log 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("audit_log")
public class AuditLog {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String actor;
    private String action;
    private String objectType;
    private String objectNo;
    private String detail;
    private LocalDateTime createdAt;
}
