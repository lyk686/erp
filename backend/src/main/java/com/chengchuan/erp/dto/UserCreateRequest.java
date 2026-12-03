package com.chengchuan.erp.dto;

import jakarta.validation.constraints.*;

public record UserCreateRequest(
        @NotBlank @Pattern(regexp = "[a-zA-Z0-9_-]{3,64}") String username,
        @NotBlank @Size(max = 100) String displayName,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Pattern(regexp = "ADMIN|OPERATOR|BUYER|WAREHOUSE|FINANCE|VIEWER") String role) {}
