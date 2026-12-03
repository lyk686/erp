package com.chengchuan.erp.vo;

import com.chengchuan.erp.entity.*;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class ReturnVO extends AfterSale {
    private String orderNo;
    private String customerName;
    private List<AfterSaleLine> lines;
    private List<Settlement> settlements;
    private List<AuditLog> timeline;
}
