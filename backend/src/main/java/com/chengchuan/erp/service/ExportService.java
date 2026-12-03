package com.chengchuan.erp.service;

import com.chengchuan.erp.dto.PageQuery;

public interface ExportService {
    String csv(String resource, PageQuery query);
}
