package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;

/** idempotency_record 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("idempotency_record")
public class IdempotencyRecord {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;
    private String requestKey;
    private String fingerprint;
    private String responseBody;
    private LocalDateTime createdAt;
}
