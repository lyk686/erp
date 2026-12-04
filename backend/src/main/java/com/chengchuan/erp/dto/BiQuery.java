package com.chengchuan.erp.dto;

import com.chengchuan.erp.common.BusinessException;
import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.*;
import java.time.temporal.ChronoUnit;

/** 销售分析统一筛选；结束日期包含当天，所有接口沿用同一业务口径。 */
@Data
public class BiQuery {
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate to;
    @Positive private Long shop_id;
    @Positive private Long warehouse_id;
    @Positive private Long product_id;
    @Pattern(regexp = "day|week|month") private String grain = "day";
    @Pattern(regexp = "shop|product") private String dimension = "shop";
    @Min(1) @Max(100000) private int page = 1;
    @Min(1) @Max(100) private int size = 15;

    public void normalize() {
        if (to == null) to = LocalDate.now(ZoneId.of("Asia/Shanghai"));
        if (from == null) from = to.minusDays(29);
        if (from.isAfter(to) || ChronoUnit.DAYS.between(from, to) >= 366
                || from.getYear() < 1001 || to.getYear() > 9998) {
            throw new BusinessException(400, "分析日期范围不合法（最多366天）");
        }
    }
    public LocalDateTime getFromTime() { return from.atStartOfDay(); }
    public LocalDateTime getToTime() { return to.plusDays(1).atStartOfDay(); }
    public int getOffset() { return (page - 1) * size; }

    public BiQuery previous() {
        long days = ChronoUnit.DAYS.between(from, to) + 1;
        BiQuery previous = new BiQuery();
        previous.setFrom(from.minusDays(days));
        previous.setTo(from.minusDays(1));
        previous.setShop_id(shop_id);
        previous.setWarehouse_id(warehouse_id);
        previous.setProduct_id(product_id);
        return previous;
    }
}
