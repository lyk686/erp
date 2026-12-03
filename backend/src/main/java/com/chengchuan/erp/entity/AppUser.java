package com.chengchuan.erp.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

import lombok.Data;
import lombok.experimental.Accessors;

/** app_user 表的数据模型。 */
@Data
@Accessors(chain = true)
@TableName("app_user")
public class AppUser {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;
    private String displayName;
    @JsonIgnore private String passwordHash;
    private String role;
    private Boolean active;
    @JsonIgnore private Integer authVersion;
}
