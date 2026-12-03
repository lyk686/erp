package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.dto.PageQuery;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** master_data 表的数据访问接口，业务规则不在此层实现。 */
public interface MasterDataMapper extends BaseMapper<MasterData> {
    @Select("SELECT * FROM master_data WHERE id=#{id} FOR UPDATE")
    MasterData selectForUpdate(@Param("id") long id);

    @Select("SELECT COUNT(*) FROM master_data WHERE kind=#{kind} AND name=#{name} AND active=TRUE")
    long countEnabledName(@Param("kind") String kind, @Param("name") String name);

    List<MasterData> selectPageRows(
            @Param("query") PageQuery query,
            @Param("limit") int limit,
            @Param("offset") int offset);

    long countPageRows(@Param("query") PageQuery query);
}
