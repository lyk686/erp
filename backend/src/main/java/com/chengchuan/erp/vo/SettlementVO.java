package com.chengchuan.erp.vo;

import com.chengchuan.erp.entity.*;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class SettlementVO extends Settlement {
    private BigDecimal outstanding;
    private List<PaymentRecord> payments;
    private List<AuditLog> timeline;
}
