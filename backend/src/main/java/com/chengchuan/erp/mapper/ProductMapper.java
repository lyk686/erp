package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.dto.PageQuery;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** product 表的数据访问接口，业务规则不在此层实现。 */
public interface ProductMapper extends BaseMapper<Product> {
    @Select("SELECT * FROM product WHERE id=#{id} FOR UPDATE")
    Product selectForUpdate(@Param("id") long id);

    List<Product> selectPageRows(
            @Param("query") PageQuery query,
            @Param("limit") int limit,
            @Param("offset") int offset);

    long countPageRows(@Param("query") PageQuery query);
}
