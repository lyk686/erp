package com.chengchuan.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record ReturnCreateRequest(
        @NotNull @Positive Long orderId,
        @NotBlank @Size(max = 1000) String reason,
        @NotEmpty @Size(max = 100) List<@Valid ReceiptLineRequest> lines) {}
