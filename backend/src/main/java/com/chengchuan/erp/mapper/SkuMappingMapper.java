package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.dto.PageQuery;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** sku_mapping 表的数据访问接口，业务规则不在此层实现。 */
public interface SkuMappingMapper extends BaseMapper<SkuMapping> {
    @Select("SELECT * FROM sku_mapping WHERE id=#{id} FOR UPDATE")
    SkuMapping selectForUpdate(@Param("id") long id);

    @Select("SELECT * FROM sku_mapping WHERE shop_id=#{shopId} AND external_sku=#{externalSku}")
    SkuMapping selectByShopSku(
            @Param("shopId") long shopId, @Param("externalSku") String externalSku);

    List<SkuMappingVO> selectPageRows(
            @Param("query") PageQuery query,
            @Param("limit") int limit,
            @Param("offset") int offset);

    long countPageRows(@Param("query") PageQuery query);
}
