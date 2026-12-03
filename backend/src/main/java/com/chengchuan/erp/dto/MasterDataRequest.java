package com.chengchuan.erp.dto;

import jakarta.validation.constraints.*;

public record MasterDataRequest(
        @NotBlank @Size(max = 30) String kind,
        @NotBlank @Size(max = 64) String code,
        @NotBlank @Size(max = 160) String name,
        @Size(max = 100) String contact,
        @Size(max = 60) String phone,
        @Size(max = 1000) String notes,
        @NotNull Boolean active) {}
