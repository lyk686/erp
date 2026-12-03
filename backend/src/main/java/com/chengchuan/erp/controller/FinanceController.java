package com.chengchuan.erp.controller;

import com.chengchuan.erp.dto.*;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.service.*;
import com.chengchuan.erp.vo.*;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class FinanceController {
    private final FinanceService financeService;
    private final QueryService queryService;

    @GetMapping("/settlements")
    public PageResult<SettlementVO> listSettlements(@Valid @ModelAttribute PageQuery query) {
        return queryService.settlements(query);
    }

    @GetMapping("/detail/settlements/{id}")
    public SettlementVO detail(@PathVariable long id) {
        return queryService.settlementDetail(id);
    }

    @PostMapping("/settlements/{id}/payments")
    @PreAuthorize("hasAnyRole('ADMIN','FINANCE')")
    public ActionResult pay(
            @PathVariable long id,
            @Valid @RequestBody PaymentRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return financeService.pay(id, request, key);
    }
}
