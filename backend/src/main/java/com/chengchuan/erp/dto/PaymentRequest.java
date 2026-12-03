package com.chengchuan.erp.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record PaymentRequest(
        @NotNull
                @DecimalMin("0.00")
                @DecimalMax("1000000000.00")
                @Digits(integer = 10, fraction = 2)
                BigDecimal amount,
        @NotBlank @Pattern(regexp = "BANK|PLATFORM|CASH") String method,
        @Size(max = 100) String referenceNo,
        @Size(max = 1000) String notes) {}
