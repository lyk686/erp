package com.chengchuan.erp.service;

import com.chengchuan.erp.vo.ActionResult;

import java.util.function.Supplier;

public interface IdempotencyService {
    ActionResult execute(
            String key, String operation, Object request, Supplier<ActionResult> action);
}
