package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.dto.PageQuery;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** inventory 表的数据访问接口，业务规则不在此层实现。 */
public interface InventoryMapper extends BaseMapper<Inventory> {
    @Select("SELECT * FROM inventory WHERE id=#{id} FOR UPDATE")
    Inventory selectForUpdate(@Param("id") long id);

    @Select(
            "SELECT * FROM inventory WHERE warehouse_id=#{warehouseId} AND product_id=#{productId}"
                + " FOR UPDATE")
    Inventory selectBalanceForUpdate(
            @Param("warehouseId") long warehouseId, @Param("productId") long productId);

    @Update(
            "UPDATE inventory SET on_hand=on_hand+#{hand},reserved=reserved+#{reserved} WHERE"
                + " id=#{id} AND on_hand+#{hand}>=reserved+#{reserved} AND reserved+#{reserved}>=0"
                + " AND on_hand+#{hand}<=100000000")
    int changeBalance(
            @Param("id") long id, @Param("hand") int hand, @Param("reserved") int reserved);

    List<InventoryVO> selectPageRows(
            @Param("query") PageQuery query,
            @Param("limit") int limit,
            @Param("offset") int offset);

    long countPageRows(@Param("query") PageQuery query);
}
