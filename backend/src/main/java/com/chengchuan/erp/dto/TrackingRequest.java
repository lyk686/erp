package com.chengchuan.erp.dto;

import jakarta.validation.constraints.*;

public record TrackingRequest(
        @NotBlank @Pattern(regexp = "IN_TRANSIT|DELIVERED") String status,
        @NotBlank @Size(max = 900) String description) {}
