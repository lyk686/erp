package com.chengchuan.erp.dto;

import jakarta.validation.constraints.*;

public record PasswordChangeRequest(
        @NotBlank @Size(max = 72) String oldPassword,
        @NotBlank @Size(min = 8, max = 72) String password) {}
