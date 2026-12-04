package com.chengchuan.erp.vo;

import com.chengchuan.erp.entity.*;

import java.util.List;

public record LookupsVO(
        List<MasterLookupVO> masters, List<ProductLookupVO> products, List<SkuMapping> mappings) {}
