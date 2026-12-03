package com.chengchuan.erp.dto;

import jakarta.validation.constraints.*;

public record ReturnInspectionLineRequest(
        @NotNull @Positive Long lineId,
        @NotNull @Min(0) @Max(100000000) Integer goodQty,
        @NotNull @Min(0) @Max(100000000) Integer damagedQty) {}
