package com.chengchuan.erp.dto;

import jakarta.validation.constraints.*;

public record UserUpdateRequest(
        @NotBlank @Size(max = 100) String displayName,
        @Size(max = 72) String password,
        @NotBlank @Pattern(regexp = "ADMIN|SALES|OPERATOR|BUYER|WAREHOUSE|AFTER_SALES|FINANCE|VIEWER") String role,
        @NotNull Boolean active) {}
