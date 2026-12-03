package com.chengchuan.erp.dto;

import jakarta.validation.constraints.*;

public record InventoryCountRequest(
        @NotNull @Positive Long warehouseId,
        @NotNull @Positive Long productId,
        @NotNull @Min(0) @Max(100000000) Integer qty,
        @NotBlank @Size(max = 1000) String reason) {}
