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
public class OrderController {
    private final OrderService orderService;
    private final QueryService queryService;

    @GetMapping("/orders")
    public PageResult<OrderVO> listOrders(@Valid @ModelAttribute PageQuery query) {
        return queryService.orders(query);
    }

    @GetMapping("/detail/orders/{id}")
    public OrderVO detail(@PathVariable long id) {
        return queryService.orderDetail(id);
    }

    @PostMapping("/orders")
    @PreAuthorize("@accessPolicy.canAction('orders:create')")
    public ActionResult create(
            @Valid @RequestBody OrderCreateRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return orderService.create(request, key);
    }

    @PostMapping("/orders/sync")
    @PreAuthorize("@accessPolicy.canAction('orders:sync')")
    public ActionResult synchronize(
            @Valid @RequestBody OrderSyncRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return orderService.synchronize(request, key);
    }

    @PostMapping("/orders/{id}/approve")
    @PreAuthorize("@accessPolicy.canAction('orders:manage')")
    public ActionResult approve(
            @PathVariable long id, @RequestHeader("Idempotency-Key") String key) {
        return orderService.approve(id, key);
    }

    @PostMapping("/orders/{id}/cancel")
    @PreAuthorize("@accessPolicy.canAction('orders:manage')")
    public ActionResult cancel(
            @PathVariable long id, @RequestHeader("Idempotency-Key") String key) {
        return orderService.cancel(id, key);
    }
}
