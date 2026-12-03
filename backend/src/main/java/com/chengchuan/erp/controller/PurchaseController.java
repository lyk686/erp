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
public class PurchaseController {
    private final PurchaseService purchaseService;
    private final QueryService queryService;

    @GetMapping("/purchases")
    public PageResult<PurchaseVO> listPurchases(@Valid @ModelAttribute PageQuery query) {
        return queryService.purchases(query);
    }

    @GetMapping("/detail/purchases/{id}")
    public PurchaseVO detail(@PathVariable long id) {
        return queryService.purchaseDetail(id);
    }

    @PostMapping("/purchases")
    @PreAuthorize("hasAnyRole('ADMIN','BUYER')")
    public ActionResult create(
            @Valid @RequestBody PurchaseCreateRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return purchaseService.create(request, key);
    }

    @PostMapping("/purchases/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN','BUYER')")
    public ActionResult approve(
            @PathVariable long id, @RequestHeader("Idempotency-Key") String key) {
        return purchaseService.approve(id, key);
    }

    @PostMapping("/purchases/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN','BUYER')")
    public ActionResult cancel(
            @PathVariable long id, @RequestHeader("Idempotency-Key") String key) {
        return purchaseService.cancel(id, key);
    }

    @PostMapping("/purchases/{id}/receive")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')")
    public ActionResult receive(
            @PathVariable long id,
            @Valid @RequestBody PurchaseReceiveRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return purchaseService.receive(id, request, key);
    }

    @PostMapping("/purchases/{id}/return")
    @PreAuthorize("hasAnyRole('ADMIN','BUYER')")
    public ActionResult returnGoods(
            @PathVariable long id,
            @Valid @RequestBody PurchaseReturnRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return purchaseService.returnGoods(id, request, key);
    }
}
