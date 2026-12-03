package com.chengchuan.erp.dto;

import jakarta.validation.constraints.*;

import lombok.Data;

import java.time.*;
import java.time.temporal.ChronoUnit;

/** GET 请求参数保持前端既有的下划线命名，统一在服务层校验。 */
@Data
public class PageQuery {
    @Min(1)
    @Max(100000)
    private int page = 1;

    @Min(1)
    @Max(100)
    private int size = 15;

    @Size(max = 200)
    private String q = "";

    private String status, kind, role;
    private Long warehouse_id, product_id, shop_id;
    private boolean low;

    @org.springframework.format.annotation.DateTimeFormat(
            iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
    private LocalDate from;

    @org.springframework.format.annotation.DateTimeFormat(
            iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
    private LocalDate to;

    public int getOffset() {
        return (page - 1) * size;
    }

    public String getSearch() {
        return "%"
                + q.trim()
                        .toLowerCase(java.util.Locale.ROOT)
                        .replace("!", "!!")
                        .replace("%", "!%")
                        .replace("_", "!_")
                + "%";
    }

    public LocalDateTime getFromTime() {
        return (from == null ? LocalDate.now().minusDays(29) : from).atStartOfDay();
    }

    public LocalDateTime getToTime() {
        return (to == null ? LocalDate.now() : to).plusDays(1).atStartOfDay();
    }

    public void validateDates() {
        if (getFromTime().isAfter(getToTime().minusDays(1))
                || ChronoUnit.DAYS.between(getFromTime(), getToTime()) > 3661) {
            throw new com.chengchuan.erp.common.BusinessException(400, "日期范围不合法（最多十年）");
        }
    }
}
