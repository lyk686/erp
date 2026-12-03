package com.chengchuan.erp.dto;

import jakarta.validation.constraints.*;

public record ShipmentRequest(
        @NotNull @Positive Long channelId, @NotBlank @Size(max = 100) String trackingNo) {}
