package com.chengchuan.erp.service;

import com.chengchuan.erp.dto.PaymentRequest;
import com.chengchuan.erp.vo.ActionResult;

import java.math.BigDecimal;

public interface FinanceService {
    void create(
            String businessKey,
            String kind,
            String sourceNo,
            String rootType,
            long rootId,
            String partner,
            BigDecimal amount);

    ActionResult pay(long id, PaymentRequest request, String key);
}
