package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** settlement 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("settlement")
public class Settlement {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String docNo;
    private String bizKey;
    private String kind;
    private String sourceNo;
    private String rootType;
    private Long rootId;
    private String partner;
    private BigDecimal amount;
    private BigDecimal paid;
    private String status;
    private LocalDateTime createdAt;
}
