package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;

import lombok.Data;
import lombok.experimental.Accessors;

/** master_data 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("master_data")
public class MasterData {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String kind;
    private String code;
    private String name;
    private String contact;
    private String phone;
    private String notes;
    private Boolean active;
}
