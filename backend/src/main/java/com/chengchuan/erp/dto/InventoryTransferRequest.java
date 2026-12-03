package com.chengchuan.erp.dto;

import jakarta.validation.constraints.*;

public record InventoryTransferRequest(
        @NotNull @Positive Long warehouseId,
        @NotNull @Positive Long targetWarehouseId,
        @NotNull @Positive Long productId,
        @NotNull @Min(1) @Max(100000000) Integer qty,
        @NotBlank @Size(max = 1000) String reason) {}
