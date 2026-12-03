package com.chengchuan.erp.service.impl;

import com.chengchuan.erp.dto.PageQuery;
import com.chengchuan.erp.service.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.util.*;

/** 只有通用 CSV 序列化使用动态列；业务请求和业务实体均为明确类型。 */
@Service
@RequiredArgsConstructor
public class ExportServiceImpl implements ExportService {
    private final QueryService queryService;
    private final ObjectMapper objectMapper;

    @Override
    public String csv(String resource, PageQuery query) {
        List<Map<String, Object>> rows = new ArrayList<>();
        if ("reports".equals(resource)) {
            Map<String, Object> report =
                    objectMapper.convertValue(
                            queryService.reports(query), new TypeReference<>() {});
            report.forEach(
                    (key, value) -> {
                        if (!(value instanceof Collection<?>) && !(value instanceof Map<?, ?>))
                            rows.add(Map.of("metric", key, "value", value));
                    });
        } else {
            for (Object item : queryService.export(resource, query)) {
                Map<String, Object> row = objectMapper.convertValue(item, new TypeReference<>() {});
                row.entrySet()
                        .removeIf(
                                entry ->
                                        entry.getValue() instanceof Collection<?>
                                                || entry.getValue() instanceof Map<?, ?>);
                rows.add(row);
            }
        }
        StringBuilder csv = new StringBuilder("\ufeff");
        if (rows.isEmpty()) return csv.toString();
        Set<String> fields = new LinkedHashSet<>();
        rows.forEach(row -> fields.addAll(row.keySet()));
        List<String> headers = new ArrayList<>(fields);
        csv.append(String.join(",", headers)).append("\r\n");
        for (Map<String, Object> row : rows) {
            for (int i = 0; i < headers.size(); i++) {
                if (i > 0) csv.append(',');
                csv.append(cell(row.get(headers.get(i))));
            }
            csv.append("\r\n");
        }
        return csv.toString();
    }

    private String cell(Object value) {
        String text = value == null ? "" : value.toString();
        String trimmed = text.stripLeading();
        if (!trimmed.isEmpty() && "=+-@\t\r\n".indexOf(trimmed.charAt(0)) >= 0) text = "'" + text;
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}
