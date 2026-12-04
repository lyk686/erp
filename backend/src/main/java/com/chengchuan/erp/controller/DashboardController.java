package com.chengchuan.erp.controller;

import com.chengchuan.erp.service.QueryService;
import com.chengchuan.erp.vo.DashboardVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DashboardController {
    private final QueryService queryService;

    @GetMapping("/dashboard")
    public DashboardVO dashboard() {
        return queryService.dashboard();
    }
}
