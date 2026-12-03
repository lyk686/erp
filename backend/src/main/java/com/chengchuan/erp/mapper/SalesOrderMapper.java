package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.dto.PageQuery;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** sales_order 表的数据访问接口，业务规则不在此层实现。 */
public interface SalesOrderMapper extends BaseMapper<SalesOrder> {
    @Select("SELECT * FROM sales_order WHERE id=#{id} FOR UPDATE")
    SalesOrder selectForUpdate(@Param("id") long id);

    @Select("SELECT * FROM sales_order WHERE shop_id=#{shopId} AND external_no=#{externalNo}")
    SalesOrder selectByPlatformOrder(
            @Param("shopId") long shopId, @Param("externalNo") String externalNo);

    List<OrderVO> selectPageRows(
            @Param("query") PageQuery query,
            @Param("limit") int limit,
            @Param("offset") int offset);

    long countPageRows(@Param("query") PageQuery query);

    OrderVO selectView(@Param("id") long id);
}
