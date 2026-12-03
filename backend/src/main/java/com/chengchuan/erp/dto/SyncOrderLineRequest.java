package com.chengchuan.erp.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record SyncOrderLineRequest(
        @NotBlank @Size(max = 100) String externalSku,
        @NotNull @Min(1) @Max(100000000) Integer qty,
        @NotNull
                @DecimalMin("0.00")
                @DecimalMax("1000000000.00")
                @Digits(integer = 10, fraction = 2)
                BigDecimal price) {}
