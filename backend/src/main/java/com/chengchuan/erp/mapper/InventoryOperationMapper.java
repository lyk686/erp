package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.dto.PageQuery;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** inventory_operation 表的数据访问接口，业务规则不在此层实现。 */
public interface InventoryOperationMapper extends BaseMapper<InventoryOperation> {
    @Select("SELECT * FROM inventory_operation WHERE id=#{id} FOR UPDATE")
    InventoryOperation selectForUpdate(@Param("id") long id);

    List<InventoryOperationVO> selectPageRows(
            @Param("query") PageQuery query,
            @Param("limit") int limit,
            @Param("offset") int offset);

    long countPageRows(@Param("query") PageQuery query);
}
