package com.chengchuan.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

public record PurchaseCreateRequest(
        @NotNull @Positive Long supplierId,
        @NotNull @Positive Long warehouseId,
        LocalDate expectedDate,
        @Size(max = 1000) String notes,
        @NotEmpty @Size(max = 100) List<@Valid OrderLineRequest> lines) {}
