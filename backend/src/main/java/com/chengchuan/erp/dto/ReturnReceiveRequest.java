package com.chengchuan.erp.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record ReturnReceiveRequest(
        @NotEmpty @Size(max = 100) List<@Valid ReturnInspectionLineRequest> lines) {}
