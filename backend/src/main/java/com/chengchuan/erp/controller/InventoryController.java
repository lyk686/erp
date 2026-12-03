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
public class InventoryController {
    private final InventoryService inventoryService;
    private final QueryService queryService;

    @GetMapping("/inventory")
    public PageResult<InventoryVO> listInventory(@Valid @ModelAttribute PageQuery query) {
        return queryService.inventory(query);
    }

    @GetMapping("/ledger")
    public PageResult<StockLedgerVO> listLedger(@Valid @ModelAttribute PageQuery query) {
        return queryService.ledger(query);
    }

    @GetMapping("/operations")
    public PageResult<InventoryOperationVO> listOperations(@Valid @ModelAttribute PageQuery query) {
        return queryService.operations(query);
    }

    @PostMapping("/inventory/count")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')")
    public ActionResult count(
            @Valid @RequestBody InventoryCountRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return inventoryService.count(request, key);
    }

    @PostMapping("/inventory/transfer")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')")
    public ActionResult transfer(
            @Valid @RequestBody InventoryTransferRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return inventoryService.transfer(request, key);
    }
}
