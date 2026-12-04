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
public class ReturnController {
    private final ReturnService returnService;
    private final QueryService queryService;

    @GetMapping("/returns")
    public PageResult<ReturnVO> listReturns(@Valid @ModelAttribute PageQuery query) {
        return queryService.returns(query);
    }

    @GetMapping("/detail/returns/{id}")
    public ReturnVO detail(@PathVariable long id) {
        return queryService.returnDetail(id);
    }

    @PostMapping("/returns")
    @PreAuthorize("@accessPolicy.canAction('returns:create')")
    public ActionResult create(
            @Valid @RequestBody ReturnCreateRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return returnService.create(request, key);
    }

    @PostMapping("/returns/{id}/approve")
    @PreAuthorize("@accessPolicy.canAction('returns:review')")
    public ActionResult approve(
            @PathVariable long id, @RequestHeader("Idempotency-Key") String key) {
        return returnService.approve(id, key);
    }

    @PostMapping("/returns/{id}/reject")
    @PreAuthorize("@accessPolicy.canAction('returns:review')")
    public ActionResult reject(
            @PathVariable long id, @RequestHeader("Idempotency-Key") String key) {
        return returnService.reject(id, key);
    }

    @PostMapping("/returns/{id}/receive")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')")
    public ActionResult receive(
            @PathVariable long id,
            @Valid @RequestBody ReturnReceiveRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return returnService.receive(id, request, key);
    }
}
