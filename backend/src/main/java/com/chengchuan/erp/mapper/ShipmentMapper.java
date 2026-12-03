package com.chengchuan.erp.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengchuan.erp.dto.PageQuery;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.util.List;

/** shipment 表的数据访问接口，业务规则不在此层实现。 */
public interface ShipmentMapper extends BaseMapper<Shipment> {
    @Select("SELECT * FROM shipment WHERE id=#{id} FOR UPDATE")
    Shipment selectForUpdate(@Param("id") long id);

    @Select("SELECT * FROM shipment WHERE order_id=#{orderId} ORDER BY id")
    List<Shipment> selectByOrder(@Param("orderId") long orderId);

    @Update("UPDATE shipment SET status='CANCELLED' WHERE order_id=#{orderId}")
    int cancelByOrder(@Param("orderId") long orderId);

    List<ShipmentVO> selectPageRows(
            @Param("query") PageQuery query,
            @Param("limit") int limit,
            @Param("offset") int offset);

    long countPageRows(@Param("query") PageQuery query);

    ShipmentVO selectView(@Param("id") long id);
}
