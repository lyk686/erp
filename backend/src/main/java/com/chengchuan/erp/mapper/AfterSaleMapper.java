package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.dto.PageQuery;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** after_sale 表的数据访问接口，业务规则不在此层实现。 */
public interface AfterSaleMapper extends BaseMapper<AfterSale> {
    @Select("SELECT * FROM after_sale WHERE id=#{id} FOR UPDATE")
    AfterSale selectForUpdate(@Param("id") long id);

    @Select("SELECT * FROM after_sale WHERE order_id=#{orderId} ORDER BY id")
    List<AfterSale> selectByOrder(@Param("orderId") long orderId);

    List<ReturnVO> selectPageRows(
            @Param("query") PageQuery query,
            @Param("limit") int limit,
            @Param("offset") int offset);

    long countPageRows(@Param("query") PageQuery query);

    ReturnVO selectView(@Param("id") long id);
}
