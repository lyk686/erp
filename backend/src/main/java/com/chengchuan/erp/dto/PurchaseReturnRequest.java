package com.chengchuan.erp.dto;

import jakarta.validation.constraints.*;

public record PurchaseReturnRequest(
        @NotNull @Positive Long lineId,
        @NotNull @Min(1) @Max(100000000) Integer qty,
        @NotBlank @Size(max = 1000) String reason) {}
