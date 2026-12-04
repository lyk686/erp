package com.chengchuan.erp.service;

import com.chengchuan.erp.dto.BiQuery;
import com.chengchuan.erp.vo.*;
import java.util.List;

public interface BiService {
    BiOverviewVO overview(BiQuery query);
    List<BiTrendVO> trend(BiQuery query);
    List<BiRankingVO> ranking(BiQuery query);
    PageResult<BiDetailVO> details(BiQuery query);
    String export(BiQuery query);
}
