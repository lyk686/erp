package com.chengchuan.erp.controller;

import com.chengchuan.erp.dto.PageQuery;
import com.chengchuan.erp.service.ExportService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Set;

@RestController
@RequestMapping("/api/export")
@RequiredArgsConstructor
public class ExportController {
    private final ExportService exportService;

    @GetMapping("/{resource}")
    public ResponseEntity<String> export(
            @PathVariable String resource, @Valid @ModelAttribute PageQuery query) {
        if (Set.of("users", "audit").contains(resource)
                && SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                        .noneMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()))) {
            throw new AccessDeniedException("需要管理员权限");
        }
        return ResponseEntity.ok()
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + resource + ".csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(exportService.csv(resource, query));
    }
}
