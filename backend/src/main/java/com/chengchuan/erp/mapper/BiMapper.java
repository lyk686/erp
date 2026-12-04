package com.chengchuan.erp.mapper;

import com.chengchuan.erp.dto.BiQuery;
import com.chengchuan.erp.vo.*;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface BiMapper {
    BiMetricsVO metrics(@Param("query") BiQuery query);
    List<BiTrendVO> trend(@Param("query") BiQuery query);
    List<BiRankingVO> ranking(@Param("query") BiQuery query);
    long countDetails(@Param("query") BiQuery query);
    List<BiDetailVO> details(@Param("query") BiQuery query,
                           @Param("limit") int limit, @Param("offset") int offset);
}
