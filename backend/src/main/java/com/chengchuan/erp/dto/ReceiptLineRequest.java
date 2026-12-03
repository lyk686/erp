package com.chengchuan.erp.dto;

import jakarta.validation.constraints.*;

public record ReceiptLineRequest(
        @NotNull @Positive Long lineId, @NotNull @Min(1) @Max(100000000) Integer qty) {}
