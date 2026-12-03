package com.chengchuan.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record OrderSyncRequest(
        @NotNull @Positive Long customerId,
        @NotNull @Positive Long shopId,
        @NotNull @Positive Long warehouseId,
        @NotBlank @Size(max = 100) String externalNo,
        @NotBlank @Size(max = 1000) String address,
        @Size(max = 1000) String notes,
        @NotEmpty @Size(max = 100) List<@Valid SyncOrderLineRequest> lines) {}
