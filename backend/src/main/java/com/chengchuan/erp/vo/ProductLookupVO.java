package com.chengchuan.erp.vo;

import java.math.BigDecimal;

public record ProductLookupVO(Long id, String code, String name, Boolean active,
                              BigDecimal purchasePrice, BigDecimal salePrice) {}
