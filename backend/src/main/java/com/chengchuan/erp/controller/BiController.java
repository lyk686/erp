package com.chengchuan.erp.controller;

import com.chengchuan.erp.dto.BiQuery;
import com.chengchuan.erp.service.BiService;
import com.chengchuan.erp.vo.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** 沿用单组织查询权限，所有已登录业务角色均可读取和导出销售分析。 */
@RestController
@RequestMapping("/api/bi")
@RequiredArgsConstructor
public class BiController {
    private final BiService service;
    @GetMapping("/overview")
    public BiOverviewVO overview(@Valid @ModelAttribute BiQuery query) { return service.overview(query); }
    @GetMapping("/sales/trend")
    public List<BiTrendVO> trend(@Valid @ModelAttribute BiQuery query) { return service.trend(query); }
    @GetMapping("/sales/ranking")
    public List<BiRankingVO> ranking(@Valid @ModelAttribute BiQuery query) { return service.ranking(query); }
    @GetMapping("/sales/details")
    public PageResult<BiDetailVO> details(@Valid @ModelAttribute BiQuery query) { return service.details(query); }
    @GetMapping("/sales/export")
    public ResponseEntity<String> export(@Valid @ModelAttribute BiQuery query) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"bi-sales.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(service.export(query));
    }
}
