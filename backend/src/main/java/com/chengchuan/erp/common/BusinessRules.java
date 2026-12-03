package com.chengchuan.erp.common;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.UUID;

/** 只包含业务通用校验，不执行 SQL，也不管理事务。 */
public final class BusinessRules {
    private BusinessRules() {}

    public static void require(boolean condition, String message) {
        if (!condition) throw new BusinessException(message);
    }

    public static <T> T found(T value) {
        if (value == null) throw new BusinessException(404, "记录不存在");
        return value;
    }

    public static void state(String current, String... allowed) {
        require(Arrays.asList(allowed).contains(current), "当前状态不允许此操作：" + current);
    }

    public static void total(BigDecimal amount) {
        require(amount.compareTo(new BigDecimal("1000000000000")) < 0, "单据金额过大");
    }

    public static String documentNo(String prefix) {
        return prefix
                + LocalDate.now().toString().replace("-", "")
                + "-"
                + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
    }

    public static String password(String value) {
        if (value == null
                || value.length() < 8
                || value.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new BusinessException(400, "密码需至少8个字符，且不超过72字节");
        }
        return value;
    }
}
