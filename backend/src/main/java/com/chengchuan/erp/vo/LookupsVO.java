package com.chengchuan.erp.vo;

import com.chengchuan.erp.entity.*;

import java.util.List;

public record LookupsVO(
        List<MasterData> masters, List<Product> products, List<SkuMapping> mappings) {}
