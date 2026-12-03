package com.chengchuan.erp.controller;

import com.chengchuan.erp.dto.*;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.service.*;
import com.chengchuan.erp.vo.*;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReportController {
    private final QueryService queryService;

    @GetMapping("/dashboard")
    public DashboardVO dashboard() {
        return queryService.dashboard();
    }

    @GetMapping("/reports")
    public ReportVO reports(@Valid @ModelAttribute PageQuery query) {
        return queryService.reports(query);
    }
}
