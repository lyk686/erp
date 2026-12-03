package com.chengchuan.erp.controller;

import com.chengchuan.erp.dto.*;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.service.*;
import com.chengchuan.erp.vo.*;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CatalogController {
    private final CatalogService catalogService;
    private final QueryService queryService;

    @GetMapping("/products")
    public PageResult<Product> listProducts(@Valid @ModelAttribute PageQuery query) {
        return queryService.products(query);
    }

    @GetMapping("/masters")
    public PageResult<MasterData> listMasters(@Valid @ModelAttribute PageQuery query) {
        return queryService.masters(query);
    }

    @GetMapping("/mappings")
    public PageResult<SkuMappingVO> listMappings(@Valid @ModelAttribute PageQuery query) {
        return queryService.mappings(query);
    }

    @GetMapping("/lookups")
    public LookupsVO lookups() {
        return queryService.lookups();
    }

    @PostMapping("/products")
    @PreAuthorize("hasAnyRole('ADMIN','BUYER')")
    public ActionResult createProductRequest(
            @Valid @RequestBody ProductRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return catalogService.saveProduct(null, request, key);
    }

    @PutMapping("/products/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BUYER')")
    public ActionResult updateProductRequest(
            @PathVariable long id,
            @Valid @RequestBody ProductRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return catalogService.saveProduct(id, request, key);
    }

    @PostMapping("/masters")
    @PreAuthorize("hasAnyRole('ADMIN','BUYER')")
    public ActionResult createMasterDataRequest(
            @Valid @RequestBody MasterDataRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return catalogService.saveMaster(null, request, key);
    }

    @PutMapping("/masters/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BUYER')")
    public ActionResult updateMasterDataRequest(
            @PathVariable long id,
            @Valid @RequestBody MasterDataRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return catalogService.saveMaster(id, request, key);
    }

    @PostMapping("/mappings")
    @PreAuthorize("hasAnyRole('ADMIN','BUYER')")
    public ActionResult createSkuMappingRequest(
            @Valid @RequestBody SkuMappingRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return catalogService.saveMapping(null, request, key);
    }

    @PutMapping("/mappings/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','BUYER')")
    public ActionResult updateSkuMappingRequest(
            @PathVariable long id,
            @Valid @RequestBody SkuMappingRequest request,
            @RequestHeader("Idempotency-Key") String key) {
        return catalogService.saveMapping(id, request, key);
    }
}
