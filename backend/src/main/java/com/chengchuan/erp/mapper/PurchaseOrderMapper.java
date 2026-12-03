package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.dto.PageQuery;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** purchase_order 表的数据访问接口，业务规则不在此层实现。 */
public interface PurchaseOrderMapper extends BaseMapper<PurchaseOrder> {
    @Select("SELECT * FROM purchase_order WHERE id=#{id} FOR UPDATE")
    PurchaseOrder selectForUpdate(@Param("id") long id);

    List<PurchaseVO> selectPageRows(
            @Param("query") PageQuery query,
            @Param("limit") int limit,
            @Param("offset") int offset);

    long countPageRows(@Param("query") PageQuery query);

    PurchaseVO selectView(@Param("id") long id);
}
