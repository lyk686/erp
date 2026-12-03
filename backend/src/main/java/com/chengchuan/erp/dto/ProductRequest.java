package com.chengchuan.erp.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank @Size(max = 64) String code,
        @NotBlank @Size(max = 160) String name,
        @NotBlank @Size(max = 100) String category,
        @Size(max = 160) String spec,
        @NotBlank @Size(max = 40) String unit,
        @NotNull
                @DecimalMin("0.00")
                @DecimalMax("1000000000.00")
                @Digits(integer = 10, fraction = 2)
                BigDecimal purchasePrice,
        @NotNull
                @DecimalMin("0.00")
                @DecimalMax("1000000000.00")
                @Digits(integer = 10, fraction = 2)
                BigDecimal salePrice,
        @NotNull @Min(0) @Max(100000000) Integer safetyStock,
        @NotNull Boolean active) {}
