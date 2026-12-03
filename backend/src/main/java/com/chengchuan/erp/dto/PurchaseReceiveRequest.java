package com.chengchuan.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record PurchaseReceiveRequest(
        @NotEmpty @Size(max = 100) List<@Valid ReceiptLineRequest> lines) {}
