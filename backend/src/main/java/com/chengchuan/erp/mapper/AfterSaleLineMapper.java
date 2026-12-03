package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** after_sale_line 表的数据访问接口，业务规则不在此层实现。 */
public interface AfterSaleLineMapper extends BaseMapper<AfterSaleLine> {
    @Select("SELECT * FROM after_sale_line WHERE id=#{id} FOR UPDATE")
    AfterSaleLine selectForUpdate(@Param("id") long id);

    @Select(
            "SELECT COALESCE(SUM(l.qty),0) FROM after_sale_line l JOIN after_sale a ON"
                + " a.id=l.return_id WHERE l.sales_line_id=#{salesLineId} AND a.status<>'REJECTED'")
    long countRequested(@Param("salesLineId") long salesLineId);

    @Select("SELECT * FROM after_sale_line WHERE return_id=#{returnId} ORDER BY product_id")
    List<AfterSaleLine> selectByReturn(@Param("returnId") long returnId);
}
