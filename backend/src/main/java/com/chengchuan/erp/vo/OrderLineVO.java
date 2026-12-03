package com.chengchuan.erp.vo;

import com.chengchuan.erp.entity.SalesLine;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class OrderLineVO extends SalesLine {
    private Integer returnable;
}
