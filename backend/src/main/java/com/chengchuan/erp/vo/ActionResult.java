package com.chengchuan.erp.vo;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ActionResult(Long id, String docNo, Boolean replayed, BigDecimal paid) {
    public static ActionResult of(long id) {
        return new ActionResult(id, null, null, null);
    }

    public static ActionResult document(long id, String no) {
        return new ActionResult(id, no, null, null);
    }
}
