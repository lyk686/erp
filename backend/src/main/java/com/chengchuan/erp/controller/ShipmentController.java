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
public class ShipmentController {
    private final ShipmentService shipmentService;
    private final QueryService queryService;

    @GetMapping("/shipments")
    public PageResult<ShipmentVO> listShipments(@Valid @ModelAttribute PageQuery query) {
        return queryService.shipments(query);
    }

    @GetMapping("/detail/shipments/{id}")
    public ShipmentVO detail(@PathVariable long id) {
        return queryService.shipmentDetail(id);
    }

    @PostMapping("/shipments/{id}/pick")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')")
    public ActionResult pick(@PathVariable long id, @RequestHeader("Idempotency-Key") String key) {
        return shipmentService.pick(id, key);
    }

    @PostMapping("/shipments/{id}/ship")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')")
    public ActionResult ship(
            @PathVariable long id,
            @Valid @RequestBody ShipmentRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return shipmentService.ship(id, request, key);
    }

    @PostMapping("/shipments/{id}/track")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE')")
    public ActionResult track(
            @PathVariable long id,
            @Valid @RequestBody TrackingRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return shipmentService.track(id, request, key);
    }
}
