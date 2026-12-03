package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.dto.PageQuery;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;
import java.util.List;

/** settlement 表的数据访问接口，业务规则不在此层实现。 */
public interface SettlementMapper extends BaseMapper<Settlement> {
    @Select("SELECT * FROM settlement WHERE id=#{id} FOR UPDATE")
    Settlement selectForUpdate(@Param("id") long id);

    @Select(
            "SELECT * FROM settlement WHERE root_type=#{rootType} AND root_id=#{rootId} ORDER BY"
                + " id")
    List<Settlement> selectByRoot(@Param("rootType") String rootType, @Param("rootId") long rootId);

    @Select("SELECT * FROM settlement WHERE source_no=#{sourceNo} ORDER BY id")
    List<Settlement> selectBySource(@Param("sourceNo") String sourceNo);

    @Select(
            "SELECT COALESCE(SUM(paid),0) FROM settlement WHERE root_type=#{rootType} AND"
                + " root_id=#{rootId} AND kind=#{kind}")
    BigDecimal sumPaid(
            @Param("rootType") String rootType,
            @Param("rootId") long rootId,
            @Param("kind") String kind);

    List<SettlementVO> selectPageRows(
            @Param("query") PageQuery query,
            @Param("limit") int limit,
            @Param("offset") int offset);

    long countPageRows(@Param("query") PageQuery query);

    SettlementVO selectView(@Param("id") long id);
}
