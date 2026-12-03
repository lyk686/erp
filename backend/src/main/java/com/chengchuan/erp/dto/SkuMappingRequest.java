package com.chengchuan.erp.dto;

import jakarta.validation.constraints.*;

public record SkuMappingRequest(
        @NotNull @Positive Long shopId,
        @NotBlank @Size(max = 100) String externalSku,
        @NotNull @Positive Long productId) {}
