package com.chengchuan.erp.service.impl;

import com.chengchuan.erp.common.BusinessException;
import com.chengchuan.erp.dto.BiQuery;
import com.chengchuan.erp.mapper.BiMapper;
import com.chengchuan.erp.service.BiService;
import com.chengchuan.erp.vo.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.math.*;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class BiServiceImpl implements BiService {
    private final BiMapper mapper;

    @Override
    public BiOverviewVO overview(BiQuery query) {
        query.normalize();
        BiQuery previous = query.previous();
        BiOverviewVO result = new BiOverviewVO();
        result.setFrom(query.getFrom()); result.setTo(query.getTo());
        result.setPreviousFrom(previous.getFrom()); result.setPreviousTo(previous.getTo());
        BiMetricsVO current = mapper.metrics(query), last = mapper.metrics(previous);
        result.setCurrent(current); result.setPrevious(last);
        result.setGrossSalesChange(change(current.getGrossSales(), last.getGrossSales()));
        result.setSalesReturnsChange(change(current.getSalesReturns(), last.getSalesReturns()));
        result.setNetSalesChange(change(current.getNetSales(), last.getNetSales()));
        result.setShippedOrdersChange(change(BigDecimal.valueOf(current.getShippedOrders()),
                BigDecimal.valueOf(last.getShippedOrders())));
        return result;
    }

    private BigDecimal change(BigDecimal current, BigDecimal previous) {
        if (previous.signum() == 0) return current.signum() == 0 ? BigDecimal.ZERO : null;
        return current.subtract(previous).multiply(BigDecimal.valueOf(100))
                .divide(previous.abs(), 2, RoundingMode.HALF_UP);
    }

    @Override
    public List<BiTrendVO> trend(BiQuery query) {
        query.normalize();
        Map<LocalDate, BiTrendVO> values = mapper.trend(query).stream()
                .collect(Collectors.toMap(BiTrendVO::getPeriod, value -> value));
        List<BiTrendVO> result = new ArrayList<>();
        LocalDate period = switch (query.getGrain()) {
            case "week" -> query.getFrom().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            case "month" -> query.getFrom().withDayOfMonth(1);
            default -> query.getFrom();
        };
        while (!period.isAfter(query.getTo())) {
            LocalDate next = switch (query.getGrain()) {
                case "week" -> period.plusWeeks(1);
                case "month" -> period.plusMonths(1);
                default -> period.plusDays(1);
            };
            BiTrendVO point = values.getOrDefault(period, new BiTrendVO());
            point.setPeriod(period);
            point.setFrom(period.isBefore(query.getFrom()) ? query.getFrom() : period);
            point.setTo(next.minusDays(1).isAfter(query.getTo()) ? query.getTo() : next.minusDays(1));
            result.add(point);
            period = next;
        }
        return result;
    }

    @Override
    public List<BiRankingVO> ranking(BiQuery query) {
        query.normalize();
        return mapper.ranking(query);
    }

    @Override
    public PageResult<BiDetailVO> details(BiQuery query) {
        query.normalize();
        return new PageResult<>(mapper.details(query, query.getSize(), query.getOffset()),
                mapper.countDetails(query), query.getPage(), query.getSize());
    }

    @Override
    public String export(BiQuery query) {
        query.normalize();
        if (mapper.countDetails(query) > 50000)
            throw new BusinessException(400, "导出最多50000行，请缩小筛选范围后重试");
        StringBuilder csv = new StringBuilder("\ufeff业务类型,业务时间,来源单号,销售单号,店铺,仓库,SKU,商品,发货数量,退货数量,单价,发货销售额,验收退货额,净销售额\r\n");
        for (BiDetailVO row : mapper.details(query, 50000, 0)) {
            List<Object> cells = List.of("SALE".equals(row.getEventType()) ? "发货" : "退货验收",
                    row.getEventTime(), row.getSourceNo(), row.getOrderNo(), row.getShopName(),
                    row.getWarehouseName(), row.getSku(), row.getProductName(), row.getShippedQty(),
                    row.getReturnedQty(), row.getPrice(), row.getGrossSales(), row.getSalesReturns(), row.getNetSales());
            csv.append(cells.stream().map(this::cell).collect(Collectors.joining(","))).append("\r\n");
        }
        return csv.toString();
    }

    private String cell(Object value) {
        String text = value.toString();
        if (!(value instanceof Number)) {
            String trimmed = text.stripLeading();
            if (!trimmed.isEmpty() && "=+-@\t\r\n".indexOf(trimmed.charAt(0)) >= 0) text = "'" + text;
        }
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}
